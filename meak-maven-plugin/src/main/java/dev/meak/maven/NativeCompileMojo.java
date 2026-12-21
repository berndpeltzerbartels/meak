package dev.meak.maven;

import dev.meak.tooling.NativeImage;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class NativeCompileMojo extends RunMojo {
    private String graalVmHome;
    private String nativeImageArgs;

    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        compile(false);
    }

    protected Path compile(boolean host) throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        if (!nativeBuild()) throw new MojoFailureException("Use meak-boot-native or meak-http-controller-native for native builds.");
        var classes = Path.of(project.getBuild().getOutputDirectory());
        String main = runtimePackage() + ".NativeApp";
        if (!Files.exists(classes.resolve(main.replace('.', '/') + ".class")))
            throw new MojoFailureException("Missing native runner. Bind meak:prepare and declare one @MeakBootApplication or @MeakHttpApplication.");
        var config = classes.resolve("META-INF/native-image/dev.meak").resolve(project.getArtifactId());
        var target = Path.of(project.getBuild().getDirectory(), "native", project.getArtifactId() + (host ? "-host" : ""));
        Files.createDirectories(target.getParent());
        var extra = new ArrayList<String>();
        if (nativeImageArgs != null && !nativeImageArgs.isBlank()) extra.addAll(List.of(nativeImageArgs.trim().split("\\s+")));
        if (host) extra.add("-march=native");
        var command = new ArrayList<String>();
        command.add(executable());
        command.addAll(NativeImage.arguments(project.getRuntimeClasspathElements().stream().map(File::new).toList(),
                config.resolve("reflect-config.json").toFile(), config.resolve("proxy-config.json").toFile(),
                extra, main, target.toFile()));
        var process = new ProcessBuilder(command).directory(project.getBasedir()).inheritIO().start();
        try {
            int status = process.waitFor();
            if (status != 0) throw new MojoFailureException("native-image exited with status " + status);
        } catch (InterruptedException ex) {
            process.destroy();
            Thread.currentThread().interrupt();
            throw new MojoFailureException("Native build interrupted", ex);
        }
        return target;
    }

    private String executable() throws MojoFailureException {
        for (String home : new String[]{graalVmHome, System.getenv("GRAALVM_HOME"), System.getProperty("java.home")}) {
            if (home == null || home.isBlank()) continue;
            var executable = Path.of(home, "bin", "native-image");
            if (Files.isExecutable(executable)) return executable.toString();
            if (home.equals(graalVmHome)) throw new MojoFailureException("Missing native-image at " + executable);
        }
        return "native-image";
    }
}
