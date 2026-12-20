package dev.meak.context;

import dev.meak.http.Controller;
import dev.meak.http.Get;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class NativeHttpContextTest {
    @Controller
    static class Hello {
        @Get("/hello")
        public String hello() {
            return "hello";
        }
    }

    @Test
    void registersHttpControllersFromTheCatalogWithoutScanning() {
        var context = new NativeAppContextBuilderImpl().withComponentClass(Hello.class).build();
        assertNotNull(context.getSingleton(Hello.class));
    }
}
