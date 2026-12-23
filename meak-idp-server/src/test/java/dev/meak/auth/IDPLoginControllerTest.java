package dev.meak.auth;

import dev.meak.UserContext;
import dev.meak.validation.ValidatorException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class IDPLoginControllerTest {

    @Test
    void validationChecksCredentialsWithoutIssuingAuthorizationCode() throws InvalidCredentialsException {
        var authenticationService = mock(IDPAuthenticationService.class);
        var idpService = mock(IDPService.class);
        var credentialService = mock(IDPCredentialService.class);
        var controller = new IDPLoginController(authenticationService, idpService, credentialService);
        var login = new IDPServerLogin("alice", "secret", "state", "https://app.example/callback");

        when(credentialService.validateUserCredentials("alice", "secret")).thenReturn(true);

        assertThatCode(() -> controller.validate(login, IDPServerLogin.class, UserContext.getInstance()))
                .doesNotThrowAnyException();

        verify(authenticationService).checkRedirectUrl("alice", "https://app.example/callback");
        verify(authenticationService, never()).login(any(), any(), any());
    }

    @Test
    void validationRejectsInvalidCredentials() throws InvalidCredentialsException {
        var authenticationService = mock(IDPAuthenticationService.class);
        var idpService = mock(IDPService.class);
        var credentialService = mock(IDPCredentialService.class);
        var controller = new IDPLoginController(authenticationService, idpService, credentialService);
        var login = new IDPServerLogin("alice", "wrong", "state", "https://app.example/callback");

        when(credentialService.validateUserCredentials("alice", "wrong")).thenReturn(false);

        assertThatThrownBy(() -> controller.validate(login, IDPServerLogin.class, UserContext.getInstance()))
                .isInstanceOf(ValidatorException.class);

        verify(authenticationService, never()).login(any(), any(), any());
        verify(authenticationService, never()).checkRedirectUrl(any(), any());
    }
}
