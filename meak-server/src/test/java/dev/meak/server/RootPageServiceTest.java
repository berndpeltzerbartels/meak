package dev.meak.server;

import dev.meak.html.HtmlParser;
import dev.meak.resource.Resources;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class RootPageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void addsPublicJavascriptFromClasspathArtifactsToRootPage() throws Exception {
        var artifactRoot = resourceRoot("web-artifact");
        Files.writeString(artifactRoot.resolve("index.html"), """
                <!DOCTYPE html>
                <html>
                <head><title>Test</title></head>
                <body></body>
                </html>
                """);
        write(artifactRoot, "public/js/artifact-extension.js", "window.artifactExtensionLoaded = true;\n");

        try (var classLoader = new URLClassLoader(new java.net.URL[]{artifactRoot.toUri().toURL()},
                Thread.currentThread().getContextClassLoader())) {
            var rootPageHtml = withContextClassLoader(classLoader, () -> {
                var service = new RootPageService(new Resources());
                service.init();
                return service.getRootPageHtml();
            });

            assertThat(rootPageHtml).contains("src=\"/js/artifact-extension.js\"");
        }
    }

    @Test
    void addsPersistentPublicStylesheetsOnlyOnce() throws Exception {
        var artifactRoot = resourceRoot("default-css-artifact");
        Files.writeString(artifactRoot.resolve("index.html"), """
                <!DOCTYPE html>
                <html>
                <head><title>Test</title></head>
                <body></body>
                </html>
                """);
        write(artifactRoot, "public/css/app.css", "body { color: red; }\n");
        write(artifactRoot, "public/default-main.css", "body { color: black; }\n");

        try (var classLoader = new URLClassLoader(new java.net.URL[]{artifactRoot.toUri().toURL()},
                Thread.currentThread().getContextClassLoader())) {
            var rootPageHtml = withContextClassLoader(classLoader, () -> {
                var service = new RootPageService(new Resources());
                service.init();
                return service.getRootPageHtml();
            });

            var links = new HtmlParser().parse(rootPageHtml).getElementsByTagName("link");
            var persistentStyles = links.stream()
                    .filter(link -> "stylesheet".equals(link.getAttributes().get("rel")))
                    .filter(link -> "true".equals(link.getAttributes().get("ignore")))
                    .map(link -> link.getAttributes().get("href"))
                    .toList();
            assertThat(persistentStyles).containsOnlyOnce("/default-main.css", "/css/app.css");
            assertThat(persistentStyles).containsSubsequence("/default-main.css", "/css/app.css");
        }
    }

    @Test
    void replacesOnlyTheThemeAndPreservesApplicationOverrides() throws Exception {
        var root = resourceRoot("theme");
        write(root, "index.html", "<html><head></head><body></body></html>");
        for (String file : new String[]{"theme", "app", "meak", "default-main", "default-theme"}) {
            write(root, "public/" + file + ".css", "");
        }
        try (var loader = new URLClassLoader(new java.net.URL[]{root.toUri().toURL()},
                Thread.currentThread().getContextClassLoader())) {
            withContextClassLoader(loader, () -> {
                var service = new RootPageService(new Resources());
                service.init();
                assertThat(service.getRootPageHtml()).containsSubsequence("/default-theme.css",
                        "/default-main.css", "/meak.css", "/app.css", "/theme.css");
                return service.getRootPageHtml();
            });
            write(root, "public/meak-theme-replacement.css", "");
            var html = withContextClassLoader(loader, () -> {
                var service = new RootPageService(new Resources());
                service.init();
                return service.getRootPageHtml();
            });
            assertThat(html).doesNotContain("/default-theme.css", "/meak.css")
                    .containsSubsequence("/default-main.css", "/meak-theme-replacement.css", "/app.css", "/theme.css");
        }
    }

    private Path resourceRoot(String directory) throws Exception {
        var root = tempDir.resolve(directory);
        Files.createDirectories(root);
        return root;
    }

    private void write(Path root, String path, String content) throws Exception {
        var file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private <T> T withContextClassLoader(ClassLoader classLoader, ThrowingSupplier<T> supplier) throws Exception {
        var original = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(classLoader);
        try {
            return supplier.get();
        } finally {
            Thread.currentThread().setContextClassLoader(original);
        }
    }

    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }
}
