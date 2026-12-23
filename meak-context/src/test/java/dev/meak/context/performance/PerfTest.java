package dev.meak.context.performance;

import dev.meak.context.AppContextBuilder;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeout;

class PerfTest {
    @Test
    void discoversAndWiresComponentsAcrossSubpackages() {
        // Cold class loading depends on the host. Guard against stalls, not machine speed.
        assertTimeout(Duration.ofSeconds(5), () -> {
            var context = AppContextBuilder.createInstance()
                    .withPackage("dev.meak.context.performance")
                    .build();
            assertThat(context.getSingleton(XC.class)).isNotNull();
        });
    }
}
