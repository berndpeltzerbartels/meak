package dev.meak.context;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class BackendBridgeTest {
    @Test
    void remoteDiscoveryExplainsTheInProcessBoundary() {
        var bridge = new BackendBridge(mock(), mock(), null);
        assertThatThrownBy(() -> bridge.invokeBackend("GET", "http://localhost:18703/meak/config", Map.of(), null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("http://localhost:18703/meak/config")
                .hasMessageContaining("MeakDistributedConfig")
                .hasMessageContaining("browser");
    }
}
