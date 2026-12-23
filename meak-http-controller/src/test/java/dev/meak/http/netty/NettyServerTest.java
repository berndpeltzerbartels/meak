package dev.meak.http.netty;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import dev.meak.UploadConfiguration;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NettyServerTest {

    private static final String NATIVE_IMAGE_PROPERTY = "org.graalvm.nativeimage.imagecode";

    @AfterEach
    void clearNativeImageProperty() {
        System.clearProperty(NATIVE_IMAGE_PROPERTY);
    }

    @Test
    void detectsNativeImageRuntime() {
        System.setProperty(NATIVE_IMAGE_PROPERTY, "runtime");

        assertThat(NettyServer.isNativeImageRuntime()).isTrue();
    }

    @Test
    void detectsJvmRuntime() {
        System.clearProperty(NATIVE_IMAGE_PROPERTY);

        assertThat(NettyServer.isNativeImageRuntime()).isFalse();
    }

    @Test
    void configuredHostBindsLoopbackAndNeverFallsBackForInvalidInput() {
        String old = System.getProperty("meak.server.host");
        try {
            System.setProperty("meak.server.host", "127.0.0.1");
            assertThat(NettyServer.bindAddress(8081)).isEqualTo(new java.net.InetSocketAddress("127.0.0.1", 8081));
            for (String invalid : java.util.List.of(" ", "https://localhost:8080")) {
                System.setProperty("meak.server.host", invalid);
                org.assertj.core.api.Assertions.assertThatThrownBy(() -> NettyServer.bindAddress(80))
                        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("meak.server.host");
            }
        } finally {
            if (old == null) System.clearProperty("meak.server.host");
            else System.setProperty("meak.server.host", old);
        }
    }

    @Test
    void stopClosesStartedServerPromptly() throws Exception {
        NettyServer server = new NettyServer(mock(NettyHttpServerHandler.class), uploadConfiguration());
        server.setPort(0);
        Thread serverThread = new Thread(() -> {
            try {
                server.start();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }, "netty-server-test");

        serverThread.start();
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (server.getPort() == 0 && System.nanoTime() < deadline) Thread.sleep(10);
        assertThat(server.getPort()).isPositive();
        waitForTcpPort(server.getPort());

        assertThatCode(server::stop).doesNotThrowAnyException();
        serverThread.join(2_500);

        assertThat(serverThread.isAlive()).isFalse();
    }

    private UploadConfiguration uploadConfiguration() {
        UploadConfiguration uploadConfiguration = mock(UploadConfiguration.class);
        when(uploadConfiguration.getMaxRequestSize()).thenReturn(1024L);
        return uploadConfiguration;
    }

    private void waitForTcpPort(int port) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < deadline) {
            try (var socket = new Socket()) {
                socket.connect(new InetSocketAddress("localhost", port), 200);
                return;
            } catch (IOException ignored) {
                Thread.sleep(50);
            }
        }
        throw new AssertionError("Netty server did not open port " + port);
    }
}
