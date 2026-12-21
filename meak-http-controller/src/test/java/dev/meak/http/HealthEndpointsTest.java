package dev.meak.http;

import dev.meak.context.ReadinessCheck;
import dev.meak.http.netty.NettyServer;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HealthEndpointsTest {
    @Test
    void livenessIgnoresDependenciesAndReadinessDoesNotExposeFailures() {
        var request = mock(HttpRequest.class);
        var response = mock(HttpResponse.class);
        when(request.getPath()).thenReturn("/health/live");
        when(request.getHttpMethod()).thenReturn(HttpMethod.POST);
        assertFalse(HealthEndpoints.handle(request, response, List.of()));
        when(request.getHttpMethod()).thenReturn(HttpMethod.GET);
        ReadinessCheck broken = () -> { throw new IllegalStateException("private details"); };
        assertTrue(HealthEndpoints.handle(request, response, List.of(broken)));
        verify(response).setStatusCode(200);
        when(request.getPath()).thenReturn("/health/ready");
        assertTrue(HealthEndpoints.handle(request, response, List.of(() -> true, broken)));
        verify(response).setStatusCode(503);
        verify(response).setBody("{\"status\":\"DOWN\"}");
    }

    @Test
    void portAcceptsBothCommandLineFormsAndRejectsInvalidValues() {
        var server = new NettyServer(null, null);
        server.configurePort(new String[]{"8090"});
        assertEquals(8090, server.getPort());
        server.configurePort(new String[]{"--port=8091"});
        assertEquals(8091, server.getPort());
        assertThrows(IllegalArgumentException.class, () -> server.configurePort(new String[]{"65536"}));
    }
}
