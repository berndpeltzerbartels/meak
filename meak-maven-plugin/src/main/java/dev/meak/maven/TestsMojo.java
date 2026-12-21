package dev.meak.maven;

import dev.meak.processor.MeakTestProcessor;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import java.io.IOException;

public final class TestsMojo extends ProcessorMojo {
    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        boolean groovy = !languageSources("groovy", ".groovy").isEmpty();
        var output = groovy ? project.getBasedir().toPath().resolve("src/test/groovy").toString()
                : project.getBuild().getTestSourceDirectory();
        process(new MeakTestProcessor(), "-Ameak.testOutputDir=" + output,
                "-Ameak.testLanguage=" + (groovy ? "groovy" : "java"));
    }
}
