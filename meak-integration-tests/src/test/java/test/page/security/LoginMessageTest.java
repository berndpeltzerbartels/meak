package test.page.security;

import dev.meak.auth.StateParameter;
import dev.meak.context.IntegrationTestContext;
import dev.meak.test.dom.InputElement;
import dev.meak.validation.ValidatorMessageResolver;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class LoginMessageTest {

    @Test
    void expiredLoginShowsOneMessageAndAUsableNewForm() {
        assertLoginMessage("expired_state_parameter", "login.state.expired");
    }

    @Test
    void invalidStateShowsADifferentMessage() {
        assertLoginMessage("invalid_state_parameter", "login.state.invalid");
    }

    private void assertLoginMessage(String error, String messageKey) {
        var context = IntegrationTestContext.builder().build();
        var messages = context.getSingleton(ValidatorMessageResolver.class).getMessages(Locale.getDefault());
        var client = context.openPage("/login.html?error=" + error);
        var document = client.getDocument();
        assertThat(document.getElementById("username")).isNotNull();
        var state = (InputElement) document.getElementById("state");
        assertThat(StateParameter.decodeAndVerify(state.getValue()).getIssuer()).isEqualTo("local");
        assertThat(document.getElementsByTagName("li").list()).hasSize(1);
        assertThat(messages).containsKey(messageKey);
        assertThat(document.asString()).containsOnlyOnce(messages.get(messageKey));
        assertThat(document.getElementById("meak-toast-container")).isNull();
    }

    @Test
    void unknownErrorDoesNotBecomeAFormMessage() {
        var client = IntegrationTestContext.builder().build().openPage("/login.html?error=arbitrary");
        assertThat(client.getDocument().getElementsByTagName("li").list()).isEmpty();
    }
}
