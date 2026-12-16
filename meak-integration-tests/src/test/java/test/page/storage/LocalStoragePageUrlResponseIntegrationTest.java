package test.page.storage;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LocalStoragePageUrlResponseIntegrationTest {

    @Test
    void actionStoresLocalStorageBeforeNavigatingWithPageUrlResponse() {
        var context = IntegrationTestContext.builder()
                .withSingleton(LocalStorageRedirectFormPage.class)
                .withSingleton(LocalStorageRedirectTargetPage.class)
                .build();

        var client = context.openPage(LocalStorageRedirectFormPage.class);
        var document = client.getDocument();
        document.getInputElementById("name").setValue("Bernd");
        document.getInputElementById("initials").setValue("BPB");

        document.getElementById("enter").click();

        assertThat(client.getLocalStorage().getItem("start"))
                .contains("\"name\":\"Bernd\"")
                .contains("\"initials\":\"BPB\"");

        assertThat(client.getDocument().getLocation().getPathname())
                .isEqualTo("/local-storage-redirect-target.html");
        assertThat(client.getDocument().getElementByTagName("title").getInnerText())
                .isEqualTo("Local storage redirect target");
        assertThat(client.getDocument().getElementById("stored-name").getInnerText()).isEqualTo("Bernd");
        assertThat(client.getDocument().getElementById("stored-initials").getInnerText()).isEqualTo("BPB");
    }
}
