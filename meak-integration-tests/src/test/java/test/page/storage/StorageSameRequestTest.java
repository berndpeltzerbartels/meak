package test.page.storage;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StorageSameRequestTest {

    @Test
    void localStorageKeyUsesSameInstanceWithinOneRequest() {
        var context = IntegrationTestContext.builder()
                .withSingleton(LocalStorageSameRequestPage.class)
                .build();

        var client = context.openPage(LocalStorageSameRequestPage.class);

        assertThat(client.getDocument().getElementById("value-from-same-request").getInnerText()).isEqualTo("43");
        assertThat(client.getLocalStorage().getItem("data")).contains("\"id\":43");
    }

    @Test
    void clientStateKeyUsesSameInstanceWithinOneRequest() {
        var context = IntegrationTestContext.builder()
                .withSingleton(ClientStateSameRequestPage.class)
                .build();

        var client = context.openPage(ClientStateSameRequestPage.class);

        assertThat(client.getDocument().getElementById("value-from-same-request").getInnerText()).isEqualTo("44");
    }
}
