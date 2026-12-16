package dev.meak.plugin;

import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XISBootRunTaskTest {

    private static final String XIS_VERSION = System.getProperty("meak.version");

    @TempDir
    Path projectDir;

    @Test
    void xisRunHelpCanRenderTaskOptions() throws IOException {
        write("settings.gradle", "rootProject.name = 'xis-run-task-test'\n");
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
                """.formatted(XIS_VERSION));

        var result = GradleRunner.create()
                .withProjectDir(projectDir.toFile())
                .withPluginClasspath()
                .withArguments("help", "--task", "xisRun")
                .build();

        assertEquals(SUCCESS, result.task(":help").getOutcome());
        assertTrue(result.getOutput().contains("--port"));
        assertTrue(result.getOutput().contains("--application-args"));
    }

    @Test
    void xisBootHttpProjectsGetRunnableJarTasks() throws IOException {
        write("settings.gradle", "rootProject.name = 'xis-boot-http-jar-task-test'\n");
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
                    implementation 'dev.meak:meak-boot-http:%s'
                }
                """.formatted(XIS_VERSION));

        var result = GradleRunner.create()
                .withProjectDir(projectDir.toFile())
                .withPluginClasspath()
                .withArguments("tasks", "--all")
                .build();

        assertEquals(SUCCESS, result.task(":tasks").getOutcome());
        assertTrue(result.getOutput().contains("xisJar"));
        assertTrue(result.getOutput().contains("xisRun"));
    }

    @Test
    void nativeProjectsGetCompileForHostTask() throws IOException {
        write("settings.gradle", "rootProject.name = 'xis-native-host-task-test'\n");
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
                """.formatted(XIS_VERSION));

        var result = GradleRunner.create()
                .withProjectDir(projectDir.toFile())
                .withPluginClasspath()
                .withArguments("tasks", "--all")
                .build();

        assertEquals(SUCCESS, result.task(":tasks").getOutcome());
        assertTrue(result.getOutput().contains("xisNativeCompile"));
        assertTrue(result.getOutput().contains("xisNativeCompileForHost"));
    }

    private void write(String relativePath, String content) throws IOException {
        var path = projectDir.resolve(relativePath);
        Files.createDirectories(path.getParent() == null ? projectDir : path.getParent());
        Files.writeString(path, content);
    }
}
