package dev.meak.maven;

import dev.meak.processor.MeakTestProcessor;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import java.io.IOException;

public final class TestsMojo extends ProcessorMojo {
    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        process(new MeakTestProcessor(), "-Ameak.testOutputDir=" + project.getBuild().getTestSourceDirectory());
    }
}
