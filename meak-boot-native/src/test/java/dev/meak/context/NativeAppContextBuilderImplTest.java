package dev.meak.context;

import dev.meak.Page;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class NativeAppContextBuilderImplTest {
    @Page("/welcome.html")
    static class Welcome {}

    @Test
    void createsCatalogComponentsWithComposedAnnotationsWithoutScanning() {
        var context = new NativeAppContextBuilderImpl().withComponentClass(Welcome.class).build();
        assertNotNull(context.getSingleton(Welcome.class));
    }
}
