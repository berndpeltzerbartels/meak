package test.reactive.buttonlocalstorage;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import test.page.storage.ButtonActionLocalStoragePage;

import static org.assertj.core.api.Assertions.assertThat;


@Disabled
class ButtonActionLocalStorageTest {

    private IntegrationTestContext testContext;

    @BeforeEach
    void setUp() {
        testContext = IntegrationTestContext.builder()
                .withSingleton(ButtonActionLocalStoragePage.class)
                .build();
    }

    @Test
    void standaloneButtonLocalStorageActionsWork() {
        // Open the page
        var client = testContext.openPage(ButtonActionLocalStoragePage.class);

        // Debug: Was steht wirklich im HTML?
        var counterElement = client.getDocument().getElementById("counter-value");

        // Click increment button
        var incrementButton = client.getDocument().getElementById("increment-standalone");
        incrementButton.click();

        // Debug: Was passiert nach dem Klick?
        counterElement = client.getDocument().getElementById("counter-value");

        // Check that the action worked using the new parsed methods
        assertThat(counterElement.getInnerText()).isNotNull();
        assertThat(client.getLocalStorage().getItem("counter")).isNotNull();

        // Test the new convenient API
        Integer counterValue = client.getLocalStorage().getIntValue("counter");
        assertThat(counterValue).isNotNull();
        System.out.println("Parsed counter value: " + counterValue);
    }

    @Test
    void localStorageButtonsHaveCorrectType() {
        var client = testContext.openPage(ButtonActionLocalStoragePage.class);

        // Check that buttons have correct type attribute
        var incrementButton = client.getDocument().getElementById("increment-standalone");
        var decrementButton = client.getDocument().getElementById("decrement-standalone");

        // Both should be type="button" to prevent form submission
        assertThat(incrementButton.getAttribute("type")).isEqualTo("button");
        assertThat(decrementButton.getAttribute("type")).isEqualTo("button");

        // Verify they have m:action attributes
        assertThat(incrementButton.hasAttribute("m:action")).isTrue();
        assertThat(decrementButton.hasAttribute("m:action")).isTrue();

        assertThat(incrementButton.getAttribute("m:action")).isEqualTo("increment-standalone");
        assertThat(decrementButton.getAttribute("m:action")).isEqualTo("decrement-standalone");
    }

    @Test
    void localStorageReactiveUpdatesWork() {
        var client = testContext.openPage(ButtonActionLocalStoragePage.class);

        // Test that reactive updates work with localStorage
        var counterElement = client.getDocument().getElementById("counter-value");

        // Initial state
        assertThat(counterElement.getInnerText()).isEqualTo("0");

        // Multiple clicks should trigger reactive updates
        var incrementButton = client.getDocument().getElementById("increment-standalone");

        for (int i = 1; i <= 5; i++) {
            incrementButton.click();

            // Each click should update both localStorage and the reactive display
            assertThat(counterElement.getInnerText()).isEqualTo(String.valueOf(i));

            // Use the new convenient API to check localStorage values
            Integer localStorageValue = client.getLocalStorage().getIntValue("counter");
            assertThat(localStorageValue).isEqualTo(i);
        }

        // Test decrement as well
        var decrementButton = client.getDocument().getElementById("decrement-standalone");

        for (int i = 4; i >= 0; i--) {
            decrementButton.click();

            assertThat(counterElement.getInnerText()).isEqualTo(String.valueOf(i));

            // Use the convenient API for localStorage assertions
            Integer localStorageValue = client.getLocalStorage().getIntValue("counter");
            assertThat(localStorageValue).isEqualTo(i);
        }
    }
}