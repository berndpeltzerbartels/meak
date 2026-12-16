package dev.meak.distributed;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PropertiesMeakDistributedConfigTest {

    @Test
    void readsConfiguredHosts() {
        var config = new PropertiesMeakDistributedConfig();

        assertThat(config.getHosts())
                .containsExactly("https://shop.example.com", "http://catalog.example.com:9000");
    }

    @Test
    void readsConfiguredAllowedOrigins() {
        var config = new PropertiesMeakDistributedConfig();

        assertThat(config.getAllowedOrigins())
                .containsExactlyInAnyOrder("https://app.example.com", "http://shell.example.com:8080");
    }
}
