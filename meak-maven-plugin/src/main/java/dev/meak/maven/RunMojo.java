package dev.meak.maven;

import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class RunMojo extends MeakMojo {
    protected String port;

    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        var classes = Path.of(project.getBuild().getOutputDirectory());
        var runner = List.of("dev.meak.boot.Runner", "dev.meak.http.Runner").stream()
                .filter(c -> Files.isRegularFile(classes.resolve(c.replace('.', '/') + ".class"))).findFirst()
                .orElseThrow(() -> new MojoFailureException("No generated MEAK runner. Configure meak-apt and declare "
                        + "@MeakBootApplication or @MeakHttpApplication. For Spring use mvn spring-boot:run."));
        var java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var command = new ProcessBuilder(java, "-cp", String.join(File.pathSeparator, project.getRuntimeClasspathElements()), runner);
        launch(command);
    }

    protected void launch(ProcessBuilder command) throws IOException, MojoFailureException {
        if (port != null && !port.isBlank()) command.command().add(port);
        var app = command.directory(project.getBasedir()).inheritIO().start();
        var shutdown = new Thread(app::destroy);
        Runtime.getRuntime().addShutdownHook(shutdown);
        try {
            int status = app.waitFor();
            if (status != 0) throw new MojoFailureException("MEAK process exited with status " + status);
        } catch (InterruptedException interrupted) {
            app.destroy();
            Thread.currentThread().interrupt();
            throw new MojoFailureException("MEAK run interrupted", interrupted);
        } finally {
            Runtime.getRuntime().removeShutdownHook(shutdown);
        }
    }
}
