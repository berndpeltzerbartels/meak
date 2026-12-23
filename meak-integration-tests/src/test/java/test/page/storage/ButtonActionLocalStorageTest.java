package test.page.storage;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ButtonActionLocalStorageTest {

    @Test
    void repeatedStandaloneActionsUpdateLocalStorageAndTheDisplayedCounter() {
        var client = IntegrationTestContext.builder()
                .withSingleton(ButtonActionLocalStoragePage.class)
                .build().openPage(ButtonActionLocalStoragePage.class);
        var document = client.getDocument();
        assertThat(document.getElementById("counter-value").getInnerText()).isEqualTo("0");
        assertThat(client.getLocalStorage().getIntValue("counter")).isZero();
        for (int step = 1; step <= 6; step++) {
            String action = step <= 3 ? "increment" : "decrement";
            int expected = step <= 3 ? step : 6 - step;
            document.getElementById(action + "-standalone").click();
            assertThat(client.getLocalStorage().getIntValue("counter")).isEqualTo(expected);
            assertThat(document.getElementById("counter-value").getInnerText()).isEqualTo(String.valueOf(expected));
        }
    }
}
