package dev.meak.maven;

import dev.meak.processor.MeakValidateProcessor;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import java.io.IOException;

public class ValidateMojo extends ProcessorMojo {
    private boolean allErrors;

    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        process(new MeakValidateProcessor(), "-Ameak.projectDir=" + project.getBasedir(), "-Ameak.allErrors=" + allErrors);
    }
}
