package dev.meak.maven;

import dev.meak.processor.MeakTemplateProcessor;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import java.io.IOException;

public final class TemplatesMojo extends ProcessorMojo {
    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        var root = project.getBasedir().toPath().resolve("src/main");
        var output = !languageSources("kotlin", ".kt").isEmpty() ? root.resolve("kotlin")
                : !languageSources("groovy", ".groovy").isEmpty() ? root.resolve("resources") : source();
        process(new MeakTemplateProcessor(), "-Ameak.outputDir=" + output,
                "-Ameak.templateSourceDirs=" + String.join(java.io.File.pathSeparator,
                        root.resolve("resources").toString(), source().toString(),
                        root.resolve("kotlin").toString(), root.resolve("groovy").toString()));
    }
}
