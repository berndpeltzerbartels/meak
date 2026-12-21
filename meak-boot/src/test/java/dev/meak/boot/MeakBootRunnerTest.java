package dev.meak.boot;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MeakBootRunnerTest {

    private static final String NATIVE_IMAGE_PROPERTY = "org.graalvm.nativeimage.imagecode";

    @AfterEach
    void clearNativeImageProperty() {
        System.clearProperty(NATIVE_IMAGE_PROPERTY);
    }

    @Test
    void standaloneRuntimeDoesNotBringJackson() {
        var loader = MeakBootRunner.class.getClassLoader();
        assertThat(loader.getResource("com/fasterxml/jackson/annotation/JsonInclude.class")).isNull();
        assertThat(loader.getResource("com/fasterxml/jackson/core/JsonParser.class")).isNull();
        assertThat(loader.getResource("com/fasterxml/jackson/databind/ObjectMapper.class")).isNull();
    }

    @Test
    void rejectsJVMRunnerInsideNativeImage() {
        System.setProperty(NATIVE_IMAGE_PROPERTY, "runtime");

        assertThatThrownBy(MeakBootRunner::rejectNativeImageRuntime)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MeakBootRunner is the JVM runner")
                .hasMessageContaining("dev.meak.boot.nativeimage.NativeApp");
    }
}
