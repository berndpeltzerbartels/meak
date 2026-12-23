package probe;

import dev.meak.http.MeakHttpApplication;
import dev.meak.http.MeakHttpRunner;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

/** Exercise the production classpath without MEAK test helpers or an application plugin. */
@MeakHttpApplication
public class ValidationProbe {
    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            MeakHttpRunner.run(ValidationProbe.class, args);
            return;
        }
        int port;
        try (var socket = new ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"))) {
            port = socket.getLocalPort();
        }
        var process = new ProcessBuilder(System.getProperty("java.home") + "/bin/java",
                "-cp", System.getProperty("java.class.path"), ValidationProbe.class.getName(),
                Integer.toString(port)).inheritIO().start();
        try {
            var client = HttpClient.newHttpClient();
            var url = URI.create("http://127.0.0.1:" + port + "/check");
            for (int i = 0; ; i++) {
                if (!process.isAlive()) throw new AssertionError("HTTP service exited during startup");
                try {
                    check(client, url, "   ", 400, "name");
                    break;
                } catch (java.net.ConnectException unavailable) {
                    if (i >= 150) throw unavailable;
                    Thread.sleep(100);
                }
            }
            check(client, url, "Ada", 200, "Ada");
        } finally {
            process.destroy();
            if (!process.waitFor(5, TimeUnit.SECONDS)) process.destroyForcibly();
        }
    }

    private static void check(HttpClient client, URI url, String name, int status, String expected) throws Exception {
        var request = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"name\":\"" + name + "\"}")).build();
        var result = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (result.statusCode() != status || !result.body().contains(expected)) {
            throw new AssertionError("Expected HTTP " + status + ", got " + result.statusCode() + " " + result.body());
        }
    }
}
