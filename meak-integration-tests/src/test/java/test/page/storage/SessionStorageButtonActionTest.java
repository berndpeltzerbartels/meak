package test.page.storage;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SessionStorageButtonActionTest {

    @Test
    void standaloneActionsDefaultToButtonsAndUpdateOnlySessionStorage() {
        var client = IntegrationTestContext.builder()
                .withSingleton(SessionStorageButtonActionTestPage.class)
                .build().openPage(SessionStorageButtonActionTestPage.class);
        var document = client.getDocument();
        assertThat(document.getElementById("counter-value").getInnerText()).isEqualTo("0");
        var increment = document.getElementById("increment-button");
        assertThat(increment.getAttribute("type")).isEqualTo("button");
        increment.click();
        assertThat(document.getElementById("counter-value").getInnerText()).isEqualTo("5");
        var decrement = document.getElementById("decrement-button");
        assertThat(decrement.getAttribute("type")).isEqualTo("button");
        decrement.click();
        assertThat(document.getElementById("counter-value").getInnerText()).isEqualTo("2");
        assertThat(client.getSessionStorage().getIntValue("counterValue")).isEqualTo(2);
        assertThat(client.getLocalStorage().getItem("counterValue")).isNull();
    }
}
