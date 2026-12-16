package dev.meak.boot.http;

import dev.meak.boot.MeakBootApplication;
import dev.meak.boot.MeakBootRunner;
import dev.meak.http.Controller;
import dev.meak.http.Get;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MeakBootHttpDependencyTest {

    @Test
    void dependencyExposesBootAndHttpControllerApi() {
        assertEquals("ok", new ProbeController().probe());
    }

    @MeakBootApplication
    static class Application {

        static void main(String[] args) {
            MeakBootRunner.run(Application.class, args);
        }
    }

    @Controller
    static class ProbeController {

        @Get("/probe")
        String probe() {
            return "ok";
        }
    }
}
