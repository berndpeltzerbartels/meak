package dev.meak.maven;

import dev.meak.tooling.ApplicationComponentCatalog;
import dev.meak.tooling.ComponentGenerator;
import dev.meak.tooling.NativeClassCatalog;
import dev.meak.tooling.NativeProxyConfig;
import dev.meak.tooling.NativeReflectionConfig;
import dev.meak.tooling.NativeResourceCatalog;
import dev.meak.tooling.NativeRunner;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.model.Resource;
import org.apache.maven.plugin.MojoFailureException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PrepareMojo extends ValidateMojo {
    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        // Validate even when only HTML changed and Maven skips Java compilation.
        var root = project.getBasedir().toPath().resolve("src/main");
        TemplateResources.prepare(List.of(source(), root.resolve("resources"), root.resolve("kotlin"),
                        root.resolve("groovy")), Path.of(project.getBuild().getOutputDirectory()),
                Path.of(project.getBuild().getDirectory(), "meak", "templates.list"));
        super.build();
        var output = Path.of(project.getBuild().getDirectory(), "generated-sources", "meak");
        var index = Path.of(project.getBuild().getDirectory(), "generated-resources", "meak");
        clean(output);
        clean(index);
        var inputs = new ArrayList<>(sources());
        inputs.addAll(languageSources("kotlin", ".kt"));
        new ComponentGenerator(project.getArtifactId(), ComponentGenerator.DEFAULT_ANNOTATIONS, inputs)
                .generate(output.toFile(), index.toFile());
        project.addCompileSourceRoot(output.toString());
        include(source(), "**/*.html");
        include(index, "**/*");
        for (String lang : List.of("kotlin", "groovy")) {
            var dir = project.getBasedir().toPath().resolve("src/main/" + lang);
            if (Files.isDirectory(dir)) include(dir, "**/*.html");
        }
        if (nativeBuild()) generateNative(inputs, output, index);
    }

    private void generateNative(List<File> inputs, Path output, Path index)
            throws IOException, DependencyResolutionRequiredException {
        var artifacts = project.getArtifacts().stream().filter(a -> List.of("compile", "runtime").contains(a.getScope()))
                .map(a -> a.getFile()).filter(java.util.Objects::nonNull).toList();
        var catalogs = new ArrayList<>(artifacts);
        catalogs.add(index.toFile());
        String id = project.getArtifactId();
        String annotation = uses("meak-http-controller-native") ? "MeakHttpApplication" : "MeakBootApplication";
        new NativeRunner(inputs, runtimePackage(), annotation, runtimePackage().replace(".nativeimage", ".") + annotation)
                .generate(output.toFile());
        new ApplicationComponentCatalog(catalogs, runtimePackage()).generate(output.toFile());
        new NativeClassCatalog(inputs, id).generate(index.toFile());
        new NativeReflectionConfig(catalogs, id).generate(index.toFile());
        new NativeProxyConfig(inputs, id).generate(index.toFile());
        var roots = new ArrayList<File>();
        for (var resource : project.getResources()) {
            var dir = new File(resource.getDirectory());
            if (!dir.equals(index.toFile())) roots.add(dir);
        }
        new NativeResourceCatalog(roots, artifacts).generate(index.toFile());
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
