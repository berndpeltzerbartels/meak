package dev.meak.auth;

import dev.meak.auth.idp.ExternalIDPService;
import dev.meak.auth.idp.ExternalIDPServices;
import dev.meak.context.AppContext;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccessForbiddenExceptionHandlerTest {

    @Test
    void localLoginIsUsedWhenApplicationProvidesLocalCredentials() {
        var appContext = mock(AppContext.class);
        when(appContext.getOptionalSingleton(LocalCredentialService.class)).thenReturn(Optional.of(mock(LocalCredentialService.class)));

        var handler = new AccessForbiddenExceptionHandler(noExternalIdps(), appContext);

        var response = handler.handleException(null, new Object[0], new AccessForbiddenException("/protected.html?mode=edit"));

        assertThat(response.getStatusCode()).isEqualTo(401);
        assertThat(response.getHeader("Location")).isEqualTo("/login.html?redirect_uri=%2Fprotected.html%3Fmode%3Dedit");
    }

    @Test
    void loginPageIsUsedWhenLocalLoginAndSingleExternalIdpExist() {
        var appContext = mock(AppContext.class);
        when(appContext.getOptionalSingleton(LocalCredentialService.class)).thenReturn(Optional.of(mock(LocalCredentialService.class)));

        var externalIdp = externalIdp("https://idp.example/login");
        var handler = new AccessForbiddenExceptionHandler(externalIdps(externalIdp), appContext);

        var response = handler.handleException(null, new Object[0], new AccessForbiddenException("/protected.html"));

        assertThat(response.getStatusCode()).isEqualTo(401);
        assertThat(response.getHeader("Location")).isEqualTo("/login.html?redirect_uri=%2Fprotected.html");
    }

    @Test
    void loginPageIsUsedWhenLocalLoginAndMultipleExternalIdpsExist() {
        var appContext = mock(AppContext.class);
        when(appContext.getOptionalSingleton(LocalCredentialService.class)).thenReturn(Optional.of(mock(LocalCredentialService.class)));

        var firstIdp = externalIdp("https://first-idp.example/login");
        var secondIdp = externalIdp("https://second-idp.example/login");
        var handler = new AccessForbiddenExceptionHandler(externalIdps(firstIdp, secondIdp), appContext);

        var response = handler.handleException(null, new Object[0], new AccessForbiddenException("/protected.html"));

        assertThat(response.getStatusCode()).isEqualTo(401);
        assertThat(response.getHeader("Location")).isEqualTo("/login.html?redirect_uri=%2Fprotected.html");
    }

    @Test
    void singleExternalIdpIsUsedDirectlyWhenNoLocalCredentialsExists() {
        var appContext = mock(AppContext.class);
        when(appContext.getOptionalSingleton(LocalCredentialService.class)).thenReturn(Optional.empty());

        var externalIdp = externalIdp("https://idp.example/login");
        var handler = new AccessForbiddenExceptionHandler(externalIdps(externalIdp), appContext);

        var response = handler.handleException(null, new Object[0], new AccessForbiddenException("/protected.html"));

        assertThat(response.getStatusCode()).isEqualTo(401);
        assertThat(response.getHeader("Location")).isEqualTo("https://idp.example/login?redirect=%2Fprotected.html");
    }

    @Test
    void singleExternalIdpIsUsedDirectlyWhenOnlyUserAccountServiceExists() {
        var appContext = mock(AppContext.class);
        when(appContext.getOptionalSingleton(LocalCredentialService.class)).thenReturn(Optional.empty());

        var externalIdp = externalIdp("https://idp.example/login");
        var handler = new AccessForbiddenExceptionHandler(externalIdps(externalIdp), appContext);

        var response = handler.handleException(null, new Object[0], new AccessForbiddenException("/protected.html"));

        assertThat(response.getStatusCode()).isEqualTo(401);
        assertThat(response.getHeader("Location")).isEqualTo("https://idp.example/login?redirect=%2Fprotected.html");
    }

    @Test
    void loginPageIsUsedWhenMultipleExternalIdpsExist() {
        var appContext = mock(AppContext.class);
        when(appContext.getOptionalSingleton(LocalCredentialService.class)).thenReturn(Optional.empty());

        var firstIdp = externalIdp("https://first-idp.example/login");
        var secondIdp = externalIdp("https://second-idp.example/login");
        var handler = new AccessForbiddenExceptionHandler(externalIdps(firstIdp, secondIdp), appContext);

        var response = handler.handleException(null, new Object[0], new AccessForbiddenException("/protected.html?mode=edit"));

        assertThat(response.getStatusCode()).isEqualTo(401);
        assertThat(response.getHeader("Location")).isEqualTo("/login.html?redirect_uri=%2Fprotected.html%3Fmode%3Dedit");
    }

    private static ExternalIDPServices noExternalIdps() {
        return externalIdps();
    }

    private static ExternalIDPServices externalIdps(ExternalIDPService... services) {
        return new ExternalIDPServices() {
            @Override
            public ExternalIDPService getServiceForIssuer(String issuer) {
                return null;
            }

            @Override
            public ExternalIDPService getExternalIDPService(String issuer) {
                return null;
            }

            @Override
            public Collection<ExternalIDPService> getExternalIDPServices() {
                return java.util.List.of(services);
            }
        };
    }

    private static ExternalIDPService externalIdp(String baseUrl) {
        return new ExternalIDPService() {
            @Override
            public String createLoginUrl(String postLoginRedirectUrl) {
                return baseUrl + "?redirect=" + java.net.URLEncoder.encode(postLoginRedirectUrl, java.nio.charset.StandardCharsets.UTF_8);
            }

            @Override
            public dev.meak.auth.idp.ExternalIDPTokens fetchTokens(String code) {
                throw new UnsupportedOperationException();
            }

            @Override
            public dev.meak.auth.idp.ExternalIDPTokens fetchRenewedTokens(String refreshToken) {
                throw new UnsupportedOperationException();
            }

            @Override
            public String createStateParameter(String urlAfterLogin) {
                throw new UnsupportedOperationException();
            }

            @Override
            public String getProviderId() {
                return "test-idp";
            }

            @Override
            public String getClientId() {
                return "client";
            }

            @Override
            public String getIssuer() {
                return "test-issuer";
            }

            @Override
            public JsonWebKey getJsonWebKey(String kid) {
                throw new UnsupportedOperationException();
            }
        };
    }
}
