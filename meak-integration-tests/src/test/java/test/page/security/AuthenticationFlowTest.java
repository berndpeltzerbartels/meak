package test.page.security;

import dev.meak.auth.UserAccountImpl;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationFlowTest {
    @Test
    void loginValidationRejectsInvalidCredentialsBeforeIssuingACode() {
        var context = IntegrationTestContext.builder().build();
        var response = context.invokeBackend("POST", "/meak/form/action", Map.of(), """
                {"pageId":"/login.html","pageUrl":"/login.html","clientId":"login-test","zoneId":"UTC",
                 "action":"login","formBinding":"login","formData":{"login":{"username":"alice","password":"wrong"}}}
                """);
        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(response.getResponseHeader("Location")).isNull();
        assertThat(response.getResponseText()).contains("validatorMessages");
    }

    @Test
    void signOutButtonPostsToTheAuthenticationControllerAndReturnsHome() {
        var account = new UserAccountImpl();
        account.setUserId("alice");
        var context = IntegrationTestContext.builder()
                .withLoggedInUser(account).withSingleton(SignOutPage.class).build();
        var client = context.openPage("/account.html");
        var button = client.getDocument().getElementById("logout");
        button.click();
        assertThat(client.getWindow().location.pathname).isEqualTo("/");
        assertThat(button.hasAttribute("disabled")).isTrue();
    }
}
