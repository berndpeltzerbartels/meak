package dev.meak.maven;

import dev.meak.processor.MeakTemplateProcessor;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import java.io.IOException;

public final class TemplatesMojo extends ProcessorMojo {
    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        process(new MeakTemplateProcessor(), "-Ameak.outputDir=" + project.getBuild().getSourceDirectory());
    }
}
