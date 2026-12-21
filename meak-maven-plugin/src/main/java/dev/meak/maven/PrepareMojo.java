package dev.meak.maven;

import dev.meak.tooling.ComponentGenerator;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.model.Resource;
import org.apache.maven.plugin.MojoFailureException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

public final class PrepareMojo extends ValidateMojo {
    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        // Validate even when only HTML changed and Maven skips Java compilation.
        super.build();
        var output = Path.of(project.getBuild().getDirectory(), "generated-sources", "meak");
        var index = Path.of(project.getBuild().getDirectory(), "generated-resources", "meak");
        clean(output);
        clean(index);
        new ComponentGenerator(project.getArtifactId(), ComponentGenerator.DEFAULT_ANNOTATIONS, sources())
                .generate(output.toFile(), index.toFile());
        project.addCompileSourceRoot(output.toString());
        include(source(), "**/*.html");
        include(index, "**/*.txt");
    }

    private void include(Path path, String pattern) {
        var resource = new Resource();
        resource.setDirectory(path.toString());
        resource.addInclude(pattern);
        project.addResource(resource);
    }

    private static void clean(Path root) throws IOException {
        if (!Files.isDirectory(root)) return;
        try (var files = Files.walk(root)) {
            for (var file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
        }
    }
}
