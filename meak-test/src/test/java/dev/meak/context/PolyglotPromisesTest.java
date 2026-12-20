package dev.meak.context;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PolyglotPromisesTest {
    @Test
    void firstControllerFailureSurvivesASecondaryJavascriptFailure() {
        var original = new IllegalArgumentException("Invalid action argument");
        var secondary = new RuntimeException("Cannot render the error response");
        assertThatThrownBy(() -> PolyglotPromises.execute(() -> {
            var response = new HttpTestResponse();
            response.onUnhandledControllerFailure(original);
            response.onUnhandledControllerFailure(new RuntimeException("Later failure"));
            throw secondary;
        })).hasCause(original).hasSuppressedException(secondary);
        assertThat(PolyglotPromises.execute(() -> "next")).isEqualTo("next");
    }

    @Test
    void directBackendCallsDoNotCarryErrorsIntoTheNextInteraction() {
        new HttpTestResponse().onUnhandledControllerFailure(new IllegalStateException("Backend only"));
        assertThat(PolyglotPromises.execute(() -> "next")).isEqualTo("next");
    }
}
