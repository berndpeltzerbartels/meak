package test.page.storage;

import dev.meak.context.IntegrationTestContext;
import dev.meak.context.TestClient;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SessionStorageTest {
    @Test
    void formActionReadsTheValueSavedByThePrecedingLinkAction() {
        var client = IntegrationTestContext.builder()
                .withSingleton(SessionStoragePage.class)
                .build().openPage("/session-storage-actions.html");
        assertStoredAndRendered(client, 100, "initial");

        client.getDocument().getElementById("action-link").click();
        assertStoredAndRendered(client, 200, "from link");

        client.getDocument().getInputElementById("value").setValue("from form");
        client.getDocument().getElementById("save-button").click();
        assertStoredAndRendered(client, 300, "from form");
    }

    private void assertStoredAndRendered(TestClient client, int id, String text) {
        assertThat(client.getSessionStorage().getItem("data"))
                .contains("\"id\":" + id, "\"value\":\"" + text + "\"");
        var document = client.getDocument();
        assertThat(document.getElementById("sessionStorageValue").getInnerText()).isEqualTo(String.valueOf(id));
        assertThat(document.getElementById("sessionStorageText").getInnerText()).isEqualTo(text);
    }
}
