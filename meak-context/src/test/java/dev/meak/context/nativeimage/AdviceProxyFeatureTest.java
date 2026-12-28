package dev.meak.context.nativeimage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class AdviceProxyFeatureTest {

    @Test
    void readsClassCatalogsFromDirectoriesAndJars(@TempDir Path temp) throws Exception {
        var classes = temp.resolve("classes");
        Files.createDirectories(classes.resolve(AdviceProxyFeature.CLASS_CATALOGS));
        Files.writeString(classes.resolve(AdviceProxyFeature.CLASS_CATALOGS + "app.txt"), "com.example.OrderServiceImpl\n\ncom.example.Shop\n");
        Files.writeString(classes.resolve(AdviceProxyFeature.CLASS_CATALOGS + "notes.md"), "com.example.Ignored\n");

        var jar = temp.resolve("library.jar");
        try (var out = new JarOutputStream(new FileOutputStream(jar.toFile()))) {
            out.putNextEntry(new JarEntry(AdviceProxyFeature.CLASS_CATALOGS + "library.txt"));
            out.write("com.example.lib.PaymentServiceImpl\ncom.example.Shop\n".getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            out.putNextEntry(new JarEntry("com/example/Other.txt"));
            out.write("com.example.NotACatalog\n".getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }

        assertEquals(List.of("com.example.OrderServiceImpl", "com.example.Shop", "com.example.lib.PaymentServiceImpl"),
                List.copyOf(AdviceProxyFeature.catalogClassNames(List.of(classes, jar, temp.resolve("missing")))));
    }

    @Test
    void reachableSubtypeWithMissingOptionalClassDoesNotFailTheImageBuild() {
        var registeredProxies = new ArrayList<List<Class<?>>>();
        var feature = new AdviceProxyFeature(type -> {
            if (type == BrokenService.class) {
                throw new NoClassDefFoundError("com/example/optional/Missing");
            }
            return List.of(Runnable.class);
        }, interfaces -> registeredProxies.add(List.of(interfaces)));

        assertDoesNotThrow(() -> feature.registerReachableSubtype(BrokenService.class));
        feature.registerReachableSubtype(WorkingService.class);

        assertEquals(List.of(List.of(Runnable.class)), registeredProxies);
    }

    static class BrokenService {
    }

    static class WorkingService {
    }
}
