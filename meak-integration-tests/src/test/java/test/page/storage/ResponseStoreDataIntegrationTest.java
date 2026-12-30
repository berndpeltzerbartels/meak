package test.page.storage;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseStoreDataIntegrationTest {

    @Test
    void pageResponseCanStoreBrowserData() {
        var client = context().openPage(ResponseStoreDataSourcePage.class);

        client.getDocument().getElementById("page").click();

        assertBrowserStorage(client, "page");
        client.openPage("/response-store-data-target.html");
        assertTargetPage(client, "page");
    }

    @Test
    void pageUrlResponseCanStoreBrowserData() {
        var client = context().openPage(ResponseStoreDataSourcePage.class);

        client.getDocument().getElementById("url").click();

        assertBrowserStorage(client, "url");
        client.openPage("/response-store-data-target.html");
        assertTargetPage(client, "url");
    }

    @Test
    void frontletResponseCanStoreBrowserData() {
        var client = context().openPage(ResponseStoreDataSourcePage.class);

        client.getDocument().getElementById("frontlet").click();

        assertBrowserStorage(client, "frontlet");
        client.openPage("/response-store-data-target.html");
        assertTargetPage(client, "frontlet");
    }

    @Test
    void frontletFormLoadsStorageKeysDeclaredOnlyByTheFrontlet() {
        var doc = context().openPage(ResponseStoreDataSourcePage.class).getDocument();
        doc.getElementById("frontlet").click();

        assertThat(doc.getInputElementById("draft-text").getValue())
                .isEqualTo("frontlet-session/frontlet-local/frontlet-client");
    }

    @Test
    void frontletFormActionReceivesItsOwnStorageAlongWithTheEditedValue() {
        var doc = context().openPage(ResponseStoreDataSourcePage.class).getDocument();
        doc.getElementById("frontlet").click();
        doc.getInputElementById("draft-text").setValue("edited");
        doc.getElementById("save-draft").click();

        assertThat(doc.getInputElementById("draft-text").getValue())
                .isEqualTo("edited/frontlet-session/frontlet-local/frontlet-client");
    }

    private IntegrationTestContext context() {
        return IntegrationTestContext.builder()
                .withSingleton(ResponseStoreDataSourcePage.class)
                .withSingleton(ResponseStoreDataTargetPage.class)
                .withSingleton(ResponseStoreDataFrontlet.class)
                .build();
    }

    private void assertBrowserStorage(dev.meak.context.TestClient client, String prefix) {
        assertThat(client.getLocalStorage().getItem(ResponseStoreDataSourcePage.LOCAL_KEY))
                .contains(prefix + "-local");
        assertThat(client.getSessionStorage().getItem(ResponseStoreDataSourcePage.SESSION_KEY))
                .contains(prefix + "-session");
    }

    private void assertTargetPage(dev.meak.context.TestClient client, String prefix) {
        assertThat(client.getDocument().getElementById("local-value").getInnerText()).isEqualTo(prefix + "-local");
        assertThat(client.getDocument().getElementById("session-value").getInnerText()).isEqualTo(prefix + "-session");
        assertThat(client.getDocument().getElementById("client-value").getInnerText()).isEqualTo(prefix + "-client");
    }
}
