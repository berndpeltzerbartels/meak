package dev.meak.boot;

import dev.meak.UserContext;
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
        @Get("/identity")
        ResponseEntity<String> identity() {
            var user = UserContext.getInstance();
            return ResponseEntity.ok(user.isAuthenticated() ? user.getUserId() : "anonymous");
        }
    }

    @Test
    void nettyResolvesEachRequestOnTheSameConnection() throws Exception {
        UserSecurityService security = (token, attributes) -> {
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
        } finally {
            server.stop();
            executor.shutdownNow();
        }
    }
}
