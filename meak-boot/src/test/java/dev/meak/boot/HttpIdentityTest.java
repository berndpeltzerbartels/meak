package dev.meak.boot;

import dev.meak.UserContext;
import dev.meak.Authenticated;
import dev.meak.Roles;
import dev.meak.http.Post;
import dev.meak.http.RequestBody;
import dev.meak.auth.token.UserSecurityService;
import dev.meak.context.IntegrationTestContext;
import dev.meak.http.Controller;
import dev.meak.http.Get;
import dev.meak.http.ResponseEntity;
import dev.meak.http.netty.NettyServer;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class HttpIdentityTest {
    @Controller
    static class IdentityController {
        @Roles("ADMIN")
        @Post("/admin")
        ResponseEntity<?> admin(@RequestBody Command command, UserContext user) {
            if (user != UserContext.getInstance() || !command.move().equals("forward")) {
                throw new IllegalStateException("Unexpected arguments");
            }
            return ResponseEntity.noContent();
        }

        record Command(String move) {}

        @Authenticated
        @Get("/profile")
        ResponseEntity<?> profile(UserContext user) {
            return ResponseEntity.ok(user.getUserId());
        }

        @Get("/identity")
        ResponseEntity<String> identity() {
            var user = UserContext.getInstance();
            return ResponseEntity.ok(user.isAuthenticated() ? user.getUserId() : "anonymous");
        }
    }

    @Test
    void nettyResolvesEachRequestOnTheSameConnection() throws Exception {
        UserSecurityService security = (token, attributes) -> {
            if ("member".equals(token.getAccessToken())) attributes.setUserId("bob");
            if ("test-cookie".equals(token.getAccessToken())) {
                attributes.setUserId("alice");
                attributes.setRoles(Set.of("ADMIN"));
            }
        };
        var context = IntegrationTestContext.builder().withSingleton(IdentityController.class)
                .withMock(UserSecurityService.class, security).build();
        var server = context.getSingleton(NettyServer.class);
        server.setPort(0);
        var executor = Executors.newSingleThreadExecutor();
        var started = executor.submit(() -> { server.start(); return null; });
        try {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (server.getPort() == 0 && !started.isDone() && System.nanoTime() < deadline) {
                Thread.sleep(10);
            }
            if (started.isDone()) started.get();
            assertThat(server.getPort()).isPositive();
            var client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
            var uri = URI.create("http://127.0.0.1:" + server.getPort() + "/identity");
            for (String cookie : new String[]{"test-cookie", "", "invalid", "test-cookie"}) {
                var request = HttpRequest.newBuilder(uri);
                if (!cookie.isEmpty()) request.header("Cookie", "access_token=" + cookie);
                var response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
                assertThat(response.statusCode()).isEqualTo(200);
                assertThat(response.body()).isEqualTo(cookie.equals("test-cookie") ? "alice" : "anonymous");
            }
            for (String cookie : new String[]{"test-cookie", "", "member", "invalid", "test-cookie"}) {
                var admin = HttpRequest.newBuilder(uri.resolve("/admin")).header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"move\":\"forward\"}"));
                var profile = HttpRequest.newBuilder(uri.resolve("/profile"));
                if (!cookie.isEmpty()) {
                    admin.header("Cookie", "access_token=" + cookie);
                    profile.header("Cookie", "access_token=" + cookie);
                }
                int expected = switch (cookie) {
                    case "test-cookie" -> 204;
                    case "member" -> 403;
                    default -> 401;
                };
                assertThat(client.send(admin.build(), HttpResponse.BodyHandlers.discarding()).statusCode())
                        .isEqualTo(expected);
                assertThat(client.send(profile.build(), HttpResponse.BodyHandlers.discarding()).statusCode())
                        .isEqualTo(expected == 401 ? 401 : 200);
            }
        } finally {
            server.stop();
            executor.shutdownNow();
        }
    }
}
