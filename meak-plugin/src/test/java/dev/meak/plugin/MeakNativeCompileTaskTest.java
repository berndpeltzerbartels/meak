package dev.meak.plugin;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MeakNativeCompileTaskTest {

    @Test
    void nativeResourceIncludePatternCoversNonClassResources() {
        var pattern = Pattern.compile(MeakNativeCompileTask.NATIVE_RESOURCE_INCLUDE_PATTERN);

        assertTrue(pattern.matcher("public/css/game.css").matches());
        assertTrue(pattern.matcher("public/js/game.js").matches());
        assertTrue(pattern.matcher("public/img/pieces/king_white.png").matches());
        assertTrue(pattern.matcher("public/img/logo.svg").matches());
        assertTrue(pattern.matcher("public/fonts/app.woff2").matches());
        assertTrue(pattern.matcher("public/img/LOGO.PNG").matches());
        assertTrue(pattern.matcher("config/local.runtime").matches());
        assertTrue(pattern.matcher("META-INF/meak/native/resources/catalog.txt").matches());

        assertFalse(pattern.matcher("dev/meak/App.class").matches());
        assertFalse(pattern.matcher("dev/meak/App.class/").matches());
        assertFalse(pattern.matcher("META-INF/versions/21/dev/meak/App.class/").matches());
        assertTrue(pattern.matcher("public/images/").matches());
        assertFalse(pattern.matcher("META-INF/versions/21/dev/meak/App.class").matches());
    }

    @Test
    void nativeImageArgsAreSplitByWhitespace() {
        assertEquals(
                java.util.List.of("-O3", "-march=native", "--pgo=profile.iprof"),
                MeakNativeCompileTask.parseNativeImageArgs("  -O3   -march=native --pgo=profile.iprof  "));
    }

    @Test
    void blankNativeImageArgsAreIgnored() {
        assertEquals(java.util.List.of(), MeakNativeCompileTask.parseNativeImageArgs("  "));
    }

    @Test
    void defaultNativeImageArgsUseGraalVmDefaults() {
        assertEquals(java.util.List.of(), MeakNativeCompileTask.DEFAULT_NATIVE_IMAGE_ARGS);
    }

    @Test
    void hostNativeImageArgsAppendNativeMarch() {
        assertEquals(
                java.util.List.of("-O3", "-march=native"),
                MeakNativeCompileTask.forHostNativeImageArgs(java.util.List.of("-O3")));
    }
}
