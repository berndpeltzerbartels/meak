package dev.meak.plugin;

import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarFile;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MeakBootRunTaskTest {

    private static final String LOCAL_REPO = "-Dmaven.repo.local=" + System.getProperty("maven.repo.local");
    private static final String MEAK_VERSION = System.getProperty("meak.version");

    @TempDir
    Path projectDir;

    @Test
    void meakRunHelpCanRenderTaskOptions() throws IOException {
        write("settings.gradle", "rootProject.name = 'meak-run-task-test'\n");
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
                    implementation 'dev.meak:meak-boot:%s'
                }
                """.formatted(MEAK_VERSION));

        var result = GradleRunner.create()
                .withProjectDir(projectDir.toFile())
                .withPluginClasspath()
                .withArguments(LOCAL_REPO, "help", "--task", "meakRun")
                .build();

        assertEquals(SUCCESS, result.task(":help").getOutcome());
        assertTrue(result.getOutput().contains("--port"));
        assertTrue(result.getOutput().contains("--application-args"));
    }

    @Test
    void bootExposesRunnableJarTasks() throws IOException {
        write("settings.gradle", "rootProject.name = 'meak-boot-jar-task-test'\n");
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
                    implementation 'dev.meak:meak-boot:%s'
                }
                """.formatted(MEAK_VERSION));

        var result = GradleRunner.create()
                .withProjectDir(projectDir.toFile())
                .withPluginClasspath()
                .withArguments(LOCAL_REPO, "tasks", "--all")
                .build();

        assertEquals(SUCCESS, result.task(":tasks").getOutcome());
        assertTrue(result.getOutput().contains("meakJar"));
        assertTrue(result.getOutput().contains("meakRun"));
    }

    @Test
    void nativeProjectsGetCompileForHostTask() throws IOException {
        write("settings.gradle", "rootProject.name = 'meak-native-host-task-test'\n");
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

        var result = GradleRunner.create()
                .withProjectDir(projectDir.toFile())
                .withPluginClasspath()
                .withArguments(LOCAL_REPO, "tasks", "--all")
                .build();

        assertEquals(SUCCESS, result.task(":tasks").getOutcome());
        assertTrue(result.getOutput().contains("meakNativeCompile"));
        assertTrue(result.getOutput().contains("meakNativeCompileForHost"));
    }

    @Test
    void bootBuildReusesConfigurationCache() throws IOException {
        write("settings.gradle", "rootProject.name = 'cached-boot'\n");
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
                    implementation 'dev.meak:meak-boot:%s'
                }
                """.formatted(MEAK_VERSION));
        write("src/main/java/example/Application.java", """
                package example;

                import dev.meak.boot.MeakBootApplication;

                @MeakBootApplication
                public class Application {}
                """);

        var runner = GradleRunner.create().withProjectDir(projectDir.toFile()).withPluginClasspath()
                .withArguments(LOCAL_REPO, "meakValidate", "meakTemplates", "test", "meakJar",
                        "--configuration-cache", "--rerun-tasks");
        runner.build();
        var replay = runner.build();
        assertTrue(replay.getOutput().contains("Reusing configuration cache"));
        assertEquals(SUCCESS, replay.task(":meakValidate").getOutcome());
        assertEquals(SUCCESS, replay.task(":meakJar").getOutcome());
        try (var jar = new JarFile(projectDir.resolve("build/libs/cached-boot.jar").toFile())) {
            assertNotNull(jar.getEntry("dev/meak/boot/Runner.class"));
        }
    }

    private void write(String relativePath, String content) throws IOException {
        var path = projectDir.resolve(relativePath);
        Files.createDirectories(path.getParent() == null ? projectDir : path.getParent());
        Files.writeString(path, content);
    }
}
