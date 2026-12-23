package dev.meak.auth;

import dev.meak.context.AppContext;
import dev.meak.http.RequestContext;
import dev.meak.server.ClientRequest;
import dev.meak.server.FrontendService;
import dev.meak.server.LocalUrlHolder;
import dev.meak.server.ServerResponse;
import dev.meak.server.UserSecurityServiceImpl;
import dev.meak.auth.token.SecurityAttributes;
import dev.meak.auth.token.TokenStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class LocalAuthenticationIntegrationTest {


    @Nested
    @DisplayName("Request without Token to Page without @Roles")
    class NoTokenNoRoles {

        private AppContext context;

        @BeforeEach
        void init() {
            context = AppContext.builder()
                    .withSingletonClass(TestUserAccountService.class)
                    .withMeak().build();
        }

        private ClientRequest clientRequest;

        @BeforeEach
        void setUp() {
            clientRequest = new ClientRequest();
            clientRequest.setPageId("/test.html");
            clientRequest.setClientId("test-client");
            clientRequest.setLocale(Locale.GERMANY);
            clientRequest.setZoneId("Europe/Berlin");
            RequestContext.createInstance(mock(), mock());
        }

        @Test
        void processModelDataRequest_shouldSucceed() {
            FrontendService frontendService = context.getSingleton(FrontendService.class);

            ServerResponse response = assertDoesNotThrow(() -> frontendService.processModelDataRequest(clientRequest));

            assertThat(response).isNotNull();
            assertThat(response.getData()).containsEntry("message", "Success");
        }
    }

    @Nested
    @DisplayName("Request with Invalid Token to Page with @Roles")
    class InvalidToken {

        private AppContext context;

        @BeforeEach
        void init() {
            context = AppContext.builder()
                    .withSingletonClass(TestUserAccountService.class)
                    .withMeak().build();
        }

        private ClientRequest clientRequest;

        @BeforeEach
        void setUp() {
            clientRequest = new ClientRequest();
            clientRequest.setPageId("/protected.html");
            clientRequest.setClientId("test-client");
            clientRequest.setLocale(Locale.GERMANY);
            clientRequest.setZoneId("Europe/Berlin");
            clientRequest.setAccessToken("this-is-an-invalid-token");
            RequestContext.createInstance(mock(), mock());
        }

        @Test
        void processModelDataRequest_shouldReturnForbidden() {
            FrontendService frontendService = context.getSingleton(FrontendService.class);

            assertThrows(AccessForbiddenException.class, () -> frontendService.processModelDataRequest(clientRequest));
        }
    }

    @Nested
    @DisplayName("Local token renewal")
    class LocalRenew {

        private AppContext context;

        @BeforeEach
        void init() {
            context = AppContext.builder()
                    .withSingletonClass(TestUserAccountService.class)
                    .withMeak().build();
            context.getSingleton(LocalUrlHolder.class).setLocalUrl("http://localhost:4711");
            var userAccount = new UserAccountImpl();
            userAccount.setUserId("alice");
            userAccount.setRoles(Set.of("USER"));
            context.getSingleton(TestUserAccountService.class).saveUserAccount(userAccount);
        }

        @Test
        void automaticRefreshAndReconnectDoNotExtendTheSession() {
            var service = context.getSingleton(LocalTokenService.class);
            var pair = service.newTokens("alice");
            var deadline = Instant.ofEpochSecond(service.decodeRenewToken(pair.getRenewToken()).getExpiresAtSeconds());
            for (var use : Set.of(TokenStatus.Use.EVENT_STREAM, TokenStatus.Use.MODEL)) {
                for (String access : Arrays.asList(pair.getAccessToken(), null,
                        service.createToken(expiredAccessTokenClaims("alice")))) {
                    var status = new TokenStatus(access, pair.getRenewToken(), use);
                    var attributes = new TestSecurityAttributes();
                    context.getSingleton(UserSecurityServiceImpl.class).update(status, attributes);
                    assertThat(attributes.getUserId()).isEqualTo("alice");
                    assertThat(status.isRenewed()).isFalse();
                    assertThat(status.getRenewToken()).isEqualTo(pair.getRenewToken());
                    if (use == TokenStatus.Use.EVENT_STREAM) assertThat(status.getSessionExpiresAt()).isEqualTo(deadline);
                }
            }
        }

        @Test
        void expiredRefreshCookieCannotRestartAPassiveSessionEvenWithinClockSkew() {
            var service = context.getSingleton(LocalTokenService.class);
            var claims = service.decodeRenewToken(service.newTokens("alice").getRenewToken());
            claims.setExpiresAtSeconds(Instant.now().getEpochSecond() - 1);
            var status = new TokenStatus(null, service.createToken(claims), TokenStatus.Use.EVENT_STREAM);
            var attributes = new TestSecurityAttributes();
            context.getSingleton(UserSecurityServiceImpl.class).update(status, attributes);
            assertThat(attributes.getUserId()).isNull();
            assertThat(status.isRenewed()).isFalse();
        }

        @Test
        void browserMayHaveAlreadyRemovedTheExpiredAccessCookie() {
            var service = context.getSingleton(LocalTokenService.class);
            var original = service.newTokens("alice");
            var status = new TokenStatus(null, original.getRenewToken());
            var attributes = new TestSecurityAttributes();

            context.getSingleton(UserSecurityServiceImpl.class).update(status, attributes);

            assertThat(attributes.getUserId()).isEqualTo("alice");
            assertThat(attributes.getRoles()).containsExactly("USER");
            assertThat(status.isRenewed()).isTrue();
            assertThat(service.decodeAccessToken(status.getAccessToken()).getUserId()).isEqualTo("alice");
            assertThat(status.getRenewToken()).isNotEqualTo(original.getRenewToken());
        }

        @Test
        void withoutUsableRefreshCookieTheRequestRemainsAnonymous() {
            var service = context.getSingleton(LocalTokenService.class);
            var original = service.newTokens("alice");
            for (String cookie : Arrays.asList(null, "", "invalid", original.getAccessToken())) {
                var status = new TokenStatus(null, cookie);
                var attributes = new TestSecurityAttributes();
                context.getSingleton(UserSecurityServiceImpl.class).update(status, attributes);
                assertThat(attributes.getUserId()).isNull();
                assertThat(attributes.getRoles()).isEmpty();
                assertThat(status.isRenewed()).isFalse();
            }
        }

        @Test
        void expiredAccessTokenWithLocalUrlIssuerIsRenewedWithLocalRenewToken() {
            var localTokenService = context.getSingleton(LocalTokenService.class);
            var tokens = localTokenService.newTokens("alice");
            var expiredAccessToken = localTokenService.createToken(expiredAccessTokenClaims("alice"));
            var tokenStatus = new TokenStatus(expiredAccessToken, tokens.getRenewToken());
            var securityAttributes = new TestSecurityAttributes();

            assertThatThrownBy(() -> localTokenService.decodeAccessToken(expiredAccessToken))
                    .isInstanceOf(TokenExpiredException.class);

            context.getSingleton(UserSecurityServiceImpl.class).update(tokenStatus, securityAttributes);

            assertThat(securityAttributes.getUserId()).isEqualTo("alice");
            assertThat(securityAttributes.getRoles()).containsExactly("USER");
            assertThat(tokenStatus.isRenewed()).isTrue();
            assertThat(tokenStatus.getAccessToken()).isNotEqualTo(expiredAccessToken);
            assertThat(tokenStatus.getRenewToken()).isNotEqualTo(tokens.getRenewToken());
        }

        @Test
        void validAccessTokenUsesRealmRolesWhenResourceRolesAreMissing() {
            var localTokenService = context.getSingleton(LocalTokenService.class);
            var accessToken = localTokenService.createToken(validRealmOnlyAccessTokenClaims("alice"));
            var tokenStatus = new TokenStatus(accessToken, "unused-renew-token");
            var securityAttributes = new TestSecurityAttributes();

            context.getSingleton(UserSecurityServiceImpl.class).update(tokenStatus, securityAttributes);

            assertThat(securityAttributes.getUserId()).isEqualTo("alice");
            assertThat(securityAttributes.getRoles()).containsExactly("USER");
            assertThat(tokenStatus.isRenewed()).isFalse();
        }

        private AccessTokenClaims expiredAccessTokenClaims(String userId) {
            var claims = new AccessTokenClaims();
            claims.setUserId(userId);
            claims.setUsername(userId);
            claims.setJwtId("expired-token");
            claims.setIssuer("http://localhost:4711");
            claims.setResourceAccess(new AccessTokenClaims.ResourceAccess(new AccessTokenClaims.ResourceAccess.Account(Set.of("USER"))));
            claims.setRealmAccess(new AccessTokenClaims.RealmAccess(Set.of("USER")));
            claims.setExpiresAtSeconds(Instant.now().minusSeconds(60).getEpochSecond());
            claims.setIssuedAtSeconds(Instant.now().minusSeconds(120).getEpochSecond());
            claims.setNotBeforeSeconds(Instant.now().minusSeconds(120).getEpochSecond());
            claims.setClientId("meak-api");
            return claims;
        }

        private AccessTokenClaims validRealmOnlyAccessTokenClaims(String userId) {
            var claims = new AccessTokenClaims();
            claims.setUserId(userId);
            claims.setUsername(userId);
            claims.setJwtId("realm-only-token");
            claims.setIssuer("http://localhost:4711");
            claims.setRealmAccess(new AccessTokenClaims.RealmAccess(Set.of("USER")));
            claims.setExpiresAtSeconds(Instant.now().plusSeconds(60).getEpochSecond());
            claims.setIssuedAtSeconds(Instant.now().minusSeconds(60).getEpochSecond());
            claims.setNotBeforeSeconds(Instant.now().minusSeconds(60).getEpochSecond());
            claims.setClientId("meak-api");
            return claims;
        }
    }


    static class TestUserAccountService implements UserAccountService<UserAccount> {

        private final Collection<UserAccount> userAccounts = new HashSet<>();

        @Override
        public Optional<UserAccount> getUserAccount(String userId) {
            return userAccounts.stream()
                    .filter(userAccount -> userAccount.getUserId().equals(userId))
                    .findFirst();
        }

        public void saveUserAccount(UserAccount userAccount) {
            getUserAccount(userAccount.getUserId()).map(UserAccountImpl.class::cast).ifPresentOrElse(
                    existingUserAccount -> existingUserAccount.setRoles(userAccount.getRoles()),
                    () -> userAccounts.add(userAccount)
            );
        }
    }

    static class TestSecurityAttributes implements SecurityAttributes {

        private String userId;
        private Set<String> roles;

        @Override
        public String getUserId() {
            return userId;
        }

        @Override
        public Set<String> getRoles() {
            return roles;
        }

        @Override
        public void setUserId(String userId) {
            this.userId = userId;
        }

        @Override
        public void setRoles(Set<String> roles) {
            this.roles = roles;
        }
    }
}
