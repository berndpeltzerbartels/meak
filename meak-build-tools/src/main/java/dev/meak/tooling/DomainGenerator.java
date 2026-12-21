package dev.meak.tooling;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class DomainGenerator {
    private DomainGenerator() {}

    public static void generate(Path root, String name, Set<String> modules, Set<File> classpath,
                                boolean preview, boolean code, Consumer<String> log) throws IOException {
        var domain = DomainModel.detect(root, name, modules, classpath);
        var files = new DomainRenderer(domain).render();
        log.accept(domain.pkg() + " | " + domain.language() + " | " + (domain.spring() ? "Spring Boot" : "MEAK Boot")
                + " | " + (domain.mongo() ? "MongoDB" : "SQL") + " | " + domain.fields());
        log.accept("Generated CRUD actions are public. Review permissions before deployment.");
        if (!domain.mongo()) log.accept("The generated change set creates " + domain.table() + " on application startup. Review it before running.");
        files.keySet().forEach(path -> log.accept("  " + path));
        if (code) files.forEach((path, source) -> log.accept("\n--- " + path + " ---\n" + source));
        write(root, files, preview || code);
        if (!preview && !code) log.accept("Created " + files.size() + " files. Review, validate and test them.");
        log.accept("After starting the application (default port): http://localhost:8080/" + domain.table() + ".html");
    }

    static void write(Path root, Map<String, String> files, boolean preview) throws IOException {
        if (preview) return;
        for (var relative : files.keySet()) {
            var target = root.resolve(relative).normalize();
            if (!target.startsWith(root) || Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalArgumentException("Cannot create " + relative + ". Choose another domain name or move the existing file.");
            }
            for (var dir = target.getParent(); !dir.equals(root); dir = dir.getParent()) {
                if (Files.exists(dir, LinkOption.NOFOLLOW_LINKS) && !Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS))
                    throw new IllegalArgumentException("Expected a source directory at " + dir + ". Check the source layout.");
            }
        }
        var created = new ArrayList<Path>();
        try {
            for (var file : files.entrySet()) {
                var path = root.resolve(file.getKey());
                Files.createDirectories(path.getParent());
                Files.createFile(path);
                created.add(path);
                Files.writeString(path, file.getValue());
            }
        } catch (IOException failure) {
            for (var path : created) {
                try { Files.deleteIfExists(path); } catch (IOException e) { failure.addSuppressed(e); }
            }
            throw failure;
        }
    }
}
