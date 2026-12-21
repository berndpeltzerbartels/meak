package dev.meak.tooling;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

public record NativeReflectionConfig(java.util.Collection<File> classCatalogFiles,
        String projectName) {
    private static final String NATIVE_CLASS_CATALOG_PREFIX = "META-INF/meak/native/classes/";

    public void generate(File outputDir) throws IOException {
        var configDir = new File(outputDir, "META-INF/native-image/dev.meak/" + projectName);
        Files.createDirectories(configDir.toPath());
        Files.writeString(new File(configDir, "reflect-config.json").toPath(),
                reflectionConfig(readClassNames()),
                StandardCharsets.UTF_8);
    }

    private Set<String> readClassNames() throws IOException {
        var classNames = new LinkedHashSet<String>();
        for (var file : classCatalogFiles) {
            if (!file.exists()) {
                continue;
            }
            if (file.isDirectory()) {
                readClassNamesFromDirectory(file, classNames);
            } else if (file.getName().endsWith(".jar")) {
                readClassNamesFromJar(file, classNames);
            }
        }
        return classNames.stream()
                .filter(name -> !name.isBlank())
                .sorted()
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static void readClassNamesFromDirectory(File directory, Set<String> classNames) throws IOException {
        try (var paths = Files.walk(directory.toPath())) {
            var files = paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().replace(File.separatorChar, '/').contains(NATIVE_CLASS_CATALOG_PREFIX))
                    .filter(path -> path.getFileName().toString().endsWith(".txt"))
                    .toList();
            for (var file : files) {
                classNames.addAll(Files.readAllLines(file, StandardCharsets.UTF_8));
            }
        }
    }

    private static void readClassNamesFromJar(File jar, Set<String> classNames) throws IOException {
        try (var jarFile = new JarFile(jar)) {
            var entries = jarFile.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (entry.isDirectory()
                        || !entry.getName().startsWith(NATIVE_CLASS_CATALOG_PREFIX)
                        || !entry.getName().endsWith(".txt")) {
                    continue;
                }
                try (var stream = jarFile.getInputStream(entry)) {
                    classNames.addAll(new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList());
                }
            }
        } catch (java.util.zip.ZipException ex) {
            throw new IllegalArgumentException("Cannot read MEAK native class catalog from " + jar, ex);
        }
    }

    private static String reflectionConfig(Set<String> classNames) {
        var entries = classNames.stream()
                .map(NativeReflectionConfig::reflectionEntry)
                .collect(Collectors.joining(",\n"));
        return "[\n" + entries + "\n]\n";
    }

    private static String reflectionEntry(String className) {
        return """
                  {
                    "name": "%s",
                    "allDeclaredConstructors": true,
                    "allDeclaredMethods": true,
                    "allDeclaredFields": true
                  }""".formatted(className);
    }
}
