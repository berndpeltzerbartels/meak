package dev.meak.maven;

import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import java.io.IOException;

public final class NativeSmokeTestMojo extends NativeCompileMojo {
    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        var selected = port == null ? "8098" : port;
        int number = Integer.parseInt(selected);
        if (number < 1 || number > 65535) throw new MojoFailureException("Use -Dmeak.port=1 through 65535.");
        var executable = compile(false);
        var app = new ProcessBuilder(executable.toString(), selected).directory(project.getBasedir()).inheritIO().start();
        try {
            var url = java.net.URI.create("http://127.0.0.1:" + number +
                    (uses("meak-http-controller-native") ? "/hello" : "/")).toURL();
            for (int i = 0; i < 75 && app.isAlive(); i++) {
                var connection = url.openConnection();
                connection.setConnectTimeout(500);
                connection.setReadTimeout(2000);
                try (var stream = connection.getInputStream()) {
                    if (!new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).isBlank()) return;
                } catch (IOException ignored) {
                    // The server may not yet be listening.
                }
                Thread.sleep(200);
            }
            throw new MojoFailureException("No successful response from " + url);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new MojoFailureException("Native smoke test interrupted", ex);
        } finally {
            app.destroy();
            try {
                if (!app.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) app.destroyForcibly();
            } catch (InterruptedException interrupted) {
                app.destroyForcibly();
                Thread.currentThread().interrupt();
            }
        }
    }
}
