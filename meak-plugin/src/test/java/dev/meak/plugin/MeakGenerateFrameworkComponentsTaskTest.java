package dev.meak.plugin;

import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarFile;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MeakGenerateFrameworkComponentsTaskTest {

    private static final String LOCAL_REPO = "-Dmaven.repo.local=" + System.getProperty("maven.repo.local");
    private static final String MEAK_VERSION = System.getProperty("meak.version");

    @TempDir
    Path projectDir;

    @Test
    void libraryJarIncludesRepositoryProxyMetadata() throws IOException {
        write("settings.gradle", "rootProject.name = 'orders'\n");
        write("build.gradle", """
                plugins {
                    id 'java-library'
                    id 'dev.meak.plugin'
                }
                repositories {
                    mavenLocal()
                    mavenCentral()
                }
                dependencies {
                    api 'dev.meak:meak-boot-native:%s'
                    api 'dev.meak:meak-sql:%s'
                }
                """.formatted(MEAK_VERSION, MEAK_VERSION));
        write("src/main/java/example/OrderRepository.java", """
                package example;

                import dev.meak.sql.Repository;

                @Repository
                interface OrderRepository {}
                """);

        GradleRunner.create().withProjectDir(projectDir.toFile()).withPluginClasspath()
                .withArguments(LOCAL_REPO, "jar").build();

        try (var jar = new JarFile(projectDir.resolve("build/libs/orders.jar").toFile())) {
            var entry = jar.getJarEntry("META-INF/native-image/dev.meak/orders/proxy-config.json");
            assertNotNull(entry);
            try (var content = jar.getInputStream(entry)) {
                assertTrue(new String(content.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)
                        .contains("\"example.OrderRepository\""));
            }
        }
    }

    @Test
    void generatedNativeComponentRegistryIncludesServices() throws IOException {
        write("settings.gradle", "rootProject.name = 'native-service-catalog-test'\n");
        write("build.gradle", """
                plugins {
                    id 'java'
                    id 'dev.meak.plugin'
                }

                repositories {
                    mavenLocal()
                    mavenCentral()
                }

                dependencies {
                    implementation 'dev.meak:meak-boot-native:%s'
                }
                """.formatted(MEAK_VERSION));
        write("src/main/java/example/DemoPage.java", """
                package example;

                import dev.meak.Page;

                @Page("/demo")
                class DemoPage {
                    DemoPage(DemoService service) {
                    }
                }
                """);
        write("src/main/java/example/DemoService.java", """
                package example;

                import dev.meak.context.Service;

                @Service
                class DemoService {
                }
                """);

        var result = GradleRunner.create()
                .withProjectDir(projectDir.toFile())
                .withPluginClasspath()
                .withArguments(LOCAL_REPO, "generateFrameworkComponents")
                .build();

        assertEquals(SUCCESS, result.task(":generateFrameworkComponents").getOutcome());
        var registry = Files.readString(projectDir.resolve(
                "build/generated/sources/meakFrameworkComponents/java/main/example/MeakGeneratedNativeServiceCatalogTestComponents.java"));
        assertTrue(registry.contains("DemoPage.class"));
        assertTrue(registry.contains("DemoService.class"));
    }

    @Test
    void generatedNativeClassCatalogIncludesPackagePrivateAndNestedTypes() throws IOException {
        write("settings.gradle", "rootProject.name = 'native-nested-class-catalog-test'\n");
        write("build.gradle", """
                plugins {
                    id 'java'
                    id 'dev.meak.plugin'
                }

                repositories {
                    mavenLocal()
                    mavenCentral()
                }

                dependencies {
                    implementation 'dev.meak:meak-boot-native:%s'
                }
                """.formatted(MEAK_VERSION));
        write("src/main/java/example/Types.java", """
                package example;

                class First {
                    record Inner(String id) {
                        record Deeper(String value) {
                        }
                    }
                }

                record Second(String name) {
                }
                """);

        var result = GradleRunner.create()
                .withProjectDir(projectDir.toFile())
                .withPluginClasspath()
                .withArguments(LOCAL_REPO, "generateNativeClassCatalog")
                .build();

        assertEquals(SUCCESS, result.task(":generateNativeClassCatalog").getOutcome());
        var catalog = Files.readAllLines(projectDir.resolve(
                "build/generated/resources/meakNativeClassCatalog/main/META-INF/meak/native/classes/native-nested-class-catalog-test.txt"));
        assertEquals(List.of(
                "example.First",
                "example.First$Inner",
                "example.First$Inner$Deeper",
                "example.Second"
        ), catalog);
    }

    private void write(String relativePath, String content) throws IOException {
        var path = projectDir.resolve(relativePath);
        Files.createDirectories(path.getParent() == null ? projectDir : path.getParent());
        Files.writeString(path, content);
    }
}
