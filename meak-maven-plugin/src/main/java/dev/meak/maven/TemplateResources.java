package dev.meak.maven;

import org.apache.maven.plugin.MojoFailureException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;

/** Keep Maven's incremental resource copy consistent with Gradle processResources. */
final class TemplateResources {
    private TemplateResources() {}

    static void prepare(List<Path> roots, Path output, Path manifest) throws IOException, MojoFailureException {
        var templates = new LinkedHashMap<String, Path>();
        for (var root : roots) {
            if (!Files.isDirectory(root)) continue;
            try (var files = Files.walk(root)) {
                for (var file : files.filter(Files::isRegularFile)
                        .filter(p -> p.toString().endsWith(".html")).sorted().toList()) {
                    String name = root.relativize(file).toString();
                    var previous = templates.putIfAbsent(name, file);
                    if (previous != null && !Files.isSameFile(previous, file)) {
                        throw new MojoFailureException("Duplicate template " + name + " in " + previous
                                + " and " + file + ". Keep only one copy.");
                    }
                }
            }
        }

        // Maven does not remove deleted resources. Only remove previously tracked HTML,
        // never other build output. Invalidate changed files even if their timestamp is older.
        if (Files.isRegularFile(manifest)) {
            for (String name : Files.readAllLines(manifest)) {
                Path target = output.resolve(name).normalize();
                if (!name.endsWith(".html") || !target.startsWith(output) || !Files.isRegularFile(target)
                        || !target.toRealPath().startsWith(output.toRealPath())) continue;
                Path source = templates.get(name);
                if (source == null || Files.mismatch(source, target) != -1) Files.delete(target);
            }
        }
        Files.createDirectories(manifest.getParent());
        Files.write(manifest, templates.keySet());
    }
}
