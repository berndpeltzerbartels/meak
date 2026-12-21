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

    Path source() {
        return Path.of(project.getBuild().getSourceDirectory());
    }

    List<File> sources() throws IOException {
        if (!Files.isDirectory(source())) return List.of();
        try (var files = Files.walk(source())) {
            return files.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".java"))
                    .sorted().map(Path::toFile).toList();
        }
    }
}
