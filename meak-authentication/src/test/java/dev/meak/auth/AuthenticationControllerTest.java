package dev.meak.auth;

import dev.meak.auth.idp.ExternalIDPService;
import dev.meak.auth.idp.ExternalIDPServices;
import dev.meak.auth.idp.ExternalIDPTokens;
import dev.meak.context.AppContext;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AuthenticationControllerTest {

    @Test
    void expiredStateRedirectsWithoutExchangingTheCode() {
        var issuedAt = Instant.now().minus(StateParameter.STATE_PARAMETER_EXPIRATION).minusSeconds(1);
        var state = StateParameter.create("/protected.html", "local", issuedAt);
        var codes = mock(CodeStore.class);
        var tokens = mock(LocalTokenService.class);
        var controller = new AuthenticationController(null, tokens, null, null, codes);

        var response = controller.authenticationCallback("local", "code", state);

        assertThat(response.getHeader("Location")).isEqualTo("/login.html?error=expired_state_parameter");
        verifyNoInteractions(codes, tokens);
    }

    @Test
    void logoutRequiresAnExplicitSameOriginRequestAndExpiresBothLocalCookies() {
        var controller = new AuthenticationController(null, null, null, null, null);
        var request = mock(dev.meak.http.HttpRequest.class);
        assertThat(controller.logout(request).getStatusCode()).isEqualTo(403);
        when(request.getHeader("X-Meak-Logout")).thenReturn("1");
        when(request.getHeader("Sec-Fetch-Site")).thenReturn("cross-site", "same-origin");
        assertThat(controller.logout(request).getStatusCode()).isEqualTo(403);
        var response = controller.logout(request);
        assertThat(response.getStatusCode()).isEqualTo(204);
        assertThat(response.getHeaders("Set-Cookie")).hasSize(2)
                .allSatisfy(cookie -> assertThat(cookie).contains("Max-Age=0", "Path=/", "HttpOnly"));
        assertThat(response.getHeaders("Set-Cookie").get(0)).startsWith("access_token=;");
        assertThat(response.getHeaders("Set-Cookie").get(1)).startsWith("refresh_token=;");
    }


    @Test
    void localLoginCodeCanOnlyBeExchangedOnce() {
        var state = StateParameter.create("/protected.html", "local");
        var tokenService = mock(TokenService.class);
        var localTokenService = mock(LocalTokenService.class);
        var appContext = mock(AppContext.class);
        var externalIDPServices = mock(ExternalIDPServices.class);
        var codeStore = new CodeStore();
        var localTokens = new ApiTokens("local-access-token", Duration.ofMinutes(5), "local-renew-token", Duration.ofHours(1));
        codeStore.store("login-code", "alice");
        when(localTokenService.newTokens("alice")).thenReturn(localTokens);

        var controller = new AuthenticationController(tokenService, localTokenService, appContext, externalIDPServices, codeStore);

        var response = controller.authenticationCallback("local", "login-code", state);

        assertThat(response.getHeader("Location")).isEqualTo("/protected.html");
        assertThatThrownBy(() -> controller.authenticationCallback("local", "login-code", state))
                .isInstanceOf(AuthenticationException.class);
        verify(localTokenService, times(1)).newTokens("alice");
    }

    @Test
    void invalidStateDoesNotUseUntrustedPayloadRedirect() {
        var issuer = "https://accounts.example";
        var state = StateParameter.create("https://evil.example/callback", issuer);
        var parts = state.split("\\.");
        var tamperedState = parts[0] + ".invalid";
        var tokenService = mock(TokenService.class);
        var localTokenService = mock(LocalTokenService.class);
        var appContext = mock(AppContext.class);
        var externalIDPServices = mock(ExternalIDPServices.class);
        var codeStore = mock(CodeStore.class);

        var controller = new AuthenticationController(tokenService, localTokenService, appContext, externalIDPServices, codeStore);

        var response = controller.authenticationCallback("provider", "code", tamperedState);

        assertThat(response.getHeader("Location")).isEqualTo("/login.html?error=invalid_state_parameter");
        verifyNoInteractions(externalIDPServices);
    }

    @Test
    void rejectsMismatchedIdentityBeforeLookingUpAccountsOrIssuingTokens() {
        var issuer = "https://issuer.example";
        var state = StateParameter.create("/protected.html", issuer);
        var decoder = mock(TokenService.class);
        var local = mock(LocalTokenService.class);
        var context = mock(AppContext.class);
        var providers = mock(ExternalIDPServices.class);
        var provider = mock(ExternalIDPService.class);
        var controller = new AuthenticationController(decoder, local, context, providers, new CodeStore());
        var tokens = new ExternalIDPTokens();
        tokens.setIdToken("identity");
        when(providers.getExternalIDPService(issuer)).thenReturn(provider);
        when(provider.getProviderId()).thenReturn("provider");
        when(provider.getClientId()).thenReturn("client");
        when(provider.fetchTokens("code")).thenReturn(tokens);
        when(decoder.extractKeyId("identity")).thenReturn("key");
        var key = new JsonWebKey();
        when(provider.getJsonWebKey("key")).thenReturn(key);
        assertThat(controller.authenticationCallback("other", "code", state).getHeader("Location"))
                .isEqualTo("/login.html?error=invalid_state_parameter");
        for (String mismatch : java.util.List.of("issuer", "audience", "nonce", "missing", "azp", "subject", "client")) {
            var claims = new IDTokenClaims();
            claims.setIssuer(mismatch.equals("issuer") ? issuer + "/" : issuer);
            claims.setAudience(mismatch.equals("audience") ? "other" : "client");
            claims.setUserId(mismatch.equals("subject") ? "" : "alice");
            claims.setAuthorizedParty(mismatch.equals("azp") ? "other" : "client");
            claims.setClientId(mismatch.equals("client") ? "other" : "client");
            if (!mismatch.equals("missing")) {
                claims.setNonce(mismatch.equals("nonce") ? "other" : StateParameter.decodeAndVerify(state).getNonce());
            }
            when(decoder.decodeIdToken("identity", key)).thenReturn(claims);
            assertThat(controller.authenticationCallback("provider", "code", state).getHeader("Location"))
                    .as(mismatch).isEqualTo("/login.html?error=invalid_identity");
        }
        verifyNoInteractions(local, context);
    }

    @Test
    void externalLoginWithCustomUserAccountServiceIssuesLocalApplicationTokens() {
        var issuer = "https://accounts.google.com";
        var state = StateParameter.create("/protected.html", issuer);
        var tokenService = mock(TokenService.class);
        var localTokenService = mock(LocalTokenService.class);
        var appContext = mock(AppContext.class);
        var externalIDPServices = mock(ExternalIDPServices.class);
        var externalIDPService = mock(ExternalIDPService.class);
        var codeStore = mock(CodeStore.class);
        var userAccountService = new SavingUserAccountService();
        var jsonWebKey = mock(JsonWebKey.class);

        var externalTokens = new ExternalIDPTokens();
        externalTokens.setAccessToken("google-access-token");
        externalTokens.setRefreshToken("google-refresh-token");
        externalTokens.setIdToken("google-id-token");
        externalTokens.setExpiresInSeconds(60);
        externalTokens.setRefreshExpiresInSeconds(120);

        when(externalIDPService.getProviderId()).thenReturn("provider");
        when(externalIDPService.getClientId()).thenReturn("client");
        var idTokenClaims = new IDTokenClaims();
        idTokenClaims.setIssuer(issuer);
        idTokenClaims.setAudience("client");
        idTokenClaims.setNonce(StateParameter.decodeAndVerify(state).getNonce());
        idTokenClaims.setUserId("google-sub");
        idTokenClaims.setEmail("user@example.test");
        idTokenClaims.setEmailVerified(true);

        var localTokens = new ApiTokens("local-access-token", Duration.ofMinutes(5), "local-renew-token", Duration.ofHours(1));

        when(externalIDPServices.getExternalIDPService(issuer)).thenReturn(externalIDPService);
        when(externalIDPService.fetchTokens("code")).thenReturn(externalTokens);
        when(externalIDPService.getJsonWebKey("kid")).thenReturn(jsonWebKey);
        when(appContext.getOptionalSingleton(UserAccountService.class)).thenReturn(Optional.of(userAccountService));
        when(tokenService.extractKeyId("google-id-token")).thenReturn("kid");
        when(tokenService.decodeIdToken("google-id-token", jsonWebKey)).thenReturn(idTokenClaims);
        when(localTokenService.newTokens(any(UserAccount.class))).thenReturn(localTokens);

        var controller = new AuthenticationController(tokenService, localTokenService, appContext, externalIDPServices, codeStore);

        var response = controller.authenticationCallback("provider", "code", state);

        assertThat(response.getHeader("Location")).isEqualTo("/protected.html");
        assertThat(response.getHeaders("Set-Cookie"))
                .anySatisfy(cookie -> assertThat(cookie).startsWith("access_token=local-access-token"))
                .anySatisfy(cookie -> assertThat(cookie).startsWith("refresh_token=local-renew-token"));
        assertThat(userAccountService.saved.get()).isNotNull();
        assertThat(userAccountService.saved.get().getUserId()).isEqualTo("google-sub");
        assertThat(userAccountService.saved.get().getRoles()).containsExactly("USER");
        verify(localTokenService).newTokens(userAccountService.saved.get());
    }

    @Test
    void externalLoginWithoutUserAccountServiceIssuesLocalApplicationTokensWithEmptyRoles() {
        var issuer = "https://accounts.google.com";
        var state = StateParameter.create("/community.html", issuer);
        var tokenService = mock(TokenService.class);
        var localTokenService = mock(LocalTokenService.class);
        var appContext = mock(AppContext.class);
        var externalIDPServices = mock(ExternalIDPServices.class);
        var externalIDPService = mock(ExternalIDPService.class);
        var codeStore = mock(CodeStore.class);
        var jsonWebKey = mock(JsonWebKey.class);

        var externalTokens = new ExternalIDPTokens();
        externalTokens.setAccessToken("google-access-token");
        externalTokens.setRefreshToken("google-refresh-token");
        externalTokens.setIdToken("google-id-token");
        externalTokens.setExpiresInSeconds(60);
        externalTokens.setRefreshExpiresInSeconds(120);

        when(externalIDPService.getProviderId()).thenReturn("provider");
        when(externalIDPService.getClientId()).thenReturn("client");
        var idTokenClaims = new IDTokenClaims();
        idTokenClaims.setIssuer(issuer);
        idTokenClaims.setAudience("client");
        idTokenClaims.setNonce(StateParameter.decodeAndVerify(state).getNonce());
        idTokenClaims.setUserId("google-sub");
        idTokenClaims.setName("Google User");
        idTokenClaims.setEmail("user@example.test");
        idTokenClaims.setEmailVerified(true);

        var localTokens = new ApiTokens("local-access-token", Duration.ofMinutes(5), "local-renew-token", Duration.ofHours(1));
        var capturedUserInfo = new AtomicReference<UserAccount>();

        when(externalIDPServices.getExternalIDPService(issuer)).thenReturn(externalIDPService);
        when(externalIDPService.fetchTokens("code")).thenReturn(externalTokens);
        when(externalIDPService.getJsonWebKey("kid")).thenReturn(jsonWebKey);
        when(appContext.getOptionalSingleton(UserAccountService.class)).thenReturn(Optional.empty());
        when(tokenService.extractKeyId("google-id-token")).thenReturn("kid");
        when(tokenService.extractKeyId("google-access-token")).thenThrow(new InvalidTokenException("opaque access token"));
        when(tokenService.decodeIdToken("google-id-token", jsonWebKey)).thenReturn(idTokenClaims);
        when(localTokenService.newTokens(any(UserAccount.class))).thenAnswer(invocation -> {
            capturedUserInfo.set(invocation.getArgument(0));
            return localTokens;
        });

        var controller = new AuthenticationController(tokenService, localTokenService, appContext, externalIDPServices, codeStore);

        var response = controller.authenticationCallback("provider", "code", state);

        assertThat(response.getHeader("Location")).isEqualTo("/community.html");
        assertThat(response.getHeaders("Set-Cookie"))
                .anySatisfy(cookie -> assertThat(cookie).startsWith("access_token=local-access-token"))
                .anySatisfy(cookie -> assertThat(cookie).startsWith("refresh_token=local-renew-token"));
        assertThat(capturedUserInfo.get().getUserId()).isEqualTo("google-sub");
        assertThat(capturedUserInfo.get().getName()).isEqualTo("Google User");
        assertThat(capturedUserInfo.get().getRoles()).isEmpty();
        verify(localTokenService).newTokens(any(UserAccount.class));
    }

    @Test
    void externalLoginWithoutUserAccountServiceCopiesRolesFromReadableExternalAccessToken() {
        var issuer = "http://localhost:8080/realms/meak";
        var state = StateParameter.create("/protected.html", issuer);
        var tokenService = mock(TokenService.class);
        var localTokenService = mock(LocalTokenService.class);
        var appContext = mock(AppContext.class);
        var externalIDPServices = mock(ExternalIDPServices.class);
        var externalIDPService = mock(ExternalIDPService.class);
        var codeStore = mock(CodeStore.class);
        var idTokenJsonWebKey = mock(JsonWebKey.class);
        var accessTokenJsonWebKey = mock(JsonWebKey.class);

        var externalTokens = new ExternalIDPTokens();
        externalTokens.setAccessToken("keycloak-access-token");
        externalTokens.setRefreshToken("keycloak-refresh-token");
        externalTokens.setIdToken("keycloak-id-token");
        externalTokens.setExpiresInSeconds(60);
        externalTokens.setRefreshExpiresInSeconds(120);

        when(externalIDPService.getProviderId()).thenReturn("provider");
        when(externalIDPService.getClientId()).thenReturn("client");
        var idTokenClaims = new IDTokenClaims();
        idTokenClaims.setIssuer(issuer);
        idTokenClaims.setAudience("client");
        idTokenClaims.setNonce(StateParameter.decodeAndVerify(state).getNonce());
        idTokenClaims.setUserId("keycloak-sub");
        idTokenClaims.setPreferredUsername("keycloak-user");

        var accessTokenClaims = new AccessTokenClaims();
        accessTokenClaims.setRoles(Set.of("USER"));

        var localTokens = new ApiTokens("local-access-token", Duration.ofMinutes(5), "local-renew-token", Duration.ofHours(1));
        var capturedUserInfo = new AtomicReference<UserAccount>();

        when(externalIDPServices.getExternalIDPService(issuer)).thenReturn(externalIDPService);
        when(externalIDPService.fetchTokens("code")).thenReturn(externalTokens);
        when(externalIDPService.getJsonWebKey("id-kid")).thenReturn(idTokenJsonWebKey);
        when(externalIDPService.getJsonWebKey("access-kid")).thenReturn(accessTokenJsonWebKey);
        when(appContext.getOptionalSingleton(UserAccountService.class)).thenReturn(Optional.empty());
        when(tokenService.extractKeyId("keycloak-id-token")).thenReturn("id-kid");
        when(tokenService.extractKeyId("keycloak-access-token")).thenReturn("access-kid");
        when(tokenService.decodeIdToken("keycloak-id-token", idTokenJsonWebKey)).thenReturn(idTokenClaims);
        when(tokenService.decodeAccessToken("keycloak-access-token", accessTokenJsonWebKey)).thenReturn(accessTokenClaims);
        when(localTokenService.newTokens(any(UserAccount.class))).thenAnswer(invocation -> {
            capturedUserInfo.set(invocation.getArgument(0));
            return localTokens;
        });

        var controller = new AuthenticationController(tokenService, localTokenService, appContext, externalIDPServices, codeStore);

        var response = controller.authenticationCallback("provider", "code", state);

        assertThat(response.getHeader("Location")).isEqualTo("/protected.html");
        assertThat(capturedUserInfo.get().getUserId()).isEqualTo("keycloak-sub");
        assertThat(capturedUserInfo.get().getPreferredUsername()).isEqualTo("keycloak-user");
        assertThat(capturedUserInfo.get().getRoles()).containsExactly("USER");
        verify(localTokenService).newTokens(any(UserAccount.class));
    }

    private static class SavingUserAccountService implements UserAccountService<UserAccountImpl> {

        private final AtomicReference<UserAccountImpl> saved = new AtomicReference<>();

        @Override
        public Optional<UserAccountImpl> getUserAccount(String userId) {
            return Optional.empty();
        }

        @Override
        public void saveUserAccount(UserAccountImpl userAccount) {
            userAccount.setRoles(Set.of("USER"));
            saved.set(userAccount);
        }
    }
}
