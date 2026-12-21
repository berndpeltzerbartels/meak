package dev.meak.maven;

import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.project.MavenProject;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

abstract class MeakMojo extends AbstractMojo {
    protected MavenProject project;

    @Override
    public final void execute() throws MojoExecutionException, MojoFailureException {
        try {
            build();
        } catch (IllegalArgumentException e) {
            throw new MojoFailureException(e.getMessage(), e);
        } catch (IOException | DependencyResolutionRequiredException e) {
            throw new MojoExecutionException("MEAK build failed: " + e.getMessage(), e);
        }
    }

    abstract void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException;

    boolean uses(String module) {
        return project.getDependencies().stream().anyMatch(d -> "dev.meak".equals(d.getGroupId())
                && module.equals(d.getArtifactId()) && !"test".equals(d.getScope()));
    }

    boolean nativeBuild() {
        return uses("meak-boot-native") || uses("meak-http-controller-native");
    }

    String runtimePackage() {
        return uses("meak-http-controller-native") ? "dev.meak.http.nativeimage" : "dev.meak.boot.nativeimage";
    }

    Path source() {
        return Path.of(project.getBuild().getSourceDirectory());
    }

    List<File> sources() throws IOException {
        return collect(source(), ".java");
    }

    List<File> languageSources(String language, String extension) throws IOException {
        return collect(project.getBasedir().toPath().resolve("src/main/" + language), extension);
    }

    List<File> collect(Path directory, String suffix) throws IOException {
        if (!Files.isDirectory(directory)) return List.of();
        try (var files = Files.walk(directory)) {
            return files.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(suffix))
                    .sorted().map(Path::toFile).toList();
        }
    }
}
