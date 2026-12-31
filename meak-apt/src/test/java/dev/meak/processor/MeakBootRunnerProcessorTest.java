package dev.meak.processor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class MeakBootRunnerProcessorTest {
    @TempDir
    Path output;

    @Test
    void bootApplicationGeneratesACompilableBootRunner() throws IOException {
        compileApplication("boot", "MeakBoot");
    }

    @Test
    void httpApplicationGeneratesACompilableHttpRunner() throws IOException {
        compileApplication("http", "MeakHttp");
    }

    private void compileApplication(String runtime, String prefix) throws IOException {
        var source = output.resolve("Application.java");
        Files.writeString(source, """
                package example;

                import dev.meak.%s.%sApplication;

                @%sApplication
                public class Application {}
                """.formatted(runtime, prefix, prefix));
        int status = ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-classpath", System.getProperty("java.class.path"),
                "-processor", MeakBootRunnerProcessor.class.getName(),
                "-d", output.toString(), "-s", output.toString(), source.toString());
        assertThat(status).isZero();
        var directory = output.resolve("dev/meak/" + runtime);
        assertThat(directory.resolve("Runner.class")).exists();
        assertThat(Files.readString(directory.resolve("Runner.java")))
                .contains(prefix + "Runner.run(example.Application.class, args)");
    }
}
