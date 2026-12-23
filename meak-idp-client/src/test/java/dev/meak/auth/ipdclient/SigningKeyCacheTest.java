package dev.meak.auth.ipdclient;

import com.google.gson.Gson;
import dev.meak.auth.AuthenticationException;
import dev.meak.auth.IDPWellKnownOpenIdConfig;
import dev.meak.auth.InvalidTokenException;
import dev.meak.auth.JsonWebKey;
import dev.meak.http.client.HttpClient;
import dev.meak.http.client.HttpResponse;
import dev.meak.http.client.RestClient;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SigningKeyCacheTest {
    private final Clock clock = mock(Clock.class);

    @Test
    void refreshesOnMissThrottlesOtherMissesAndRetiresKeys() {
        var requests = new AtomicInteger();
        var cache = new SigningKeyCache(clock, () -> switch (requests.incrementAndGet()) {
            case 1 -> keys("old");
            case 2 -> keys("old", "new");
            default -> keys("new");
        });
        when(clock.instant()).thenReturn(Instant.EPOCH);
        cache.load();
        assertEquals("new", cache.get("new").getKeyId());
        assertEquals("old", cache.get("old").getKeyId());
        for (int i = 0; i < 10; i++) {
            assertThrows(InvalidTokenException.class, () -> cache.get("missing"));
        }
        assertEquals(2, requests.get());
        when(clock.instant()).thenReturn(Instant.EPOCH.plusSeconds(300));
        assertThrows(InvalidTokenException.class, () -> cache.get("old"));
        assertEquals("new", cache.get("new").getKeyId());
        assertEquals(3, requests.get());
    }

    @Test
    void doesNotExtendTrustDuringOutageAndRecovers() {
        var requests = new AtomicInteger();
        var cache = new SigningKeyCache(clock, () -> switch (requests.incrementAndGet()) {
            case 1, 4 -> keys("valid");
            default -> throw new AuthenticationException();
        });
        when(clock.instant()).thenReturn(Instant.EPOCH);
        cache.load();
        assertThrows(AuthenticationException.class, () -> cache.get("unknown"));
        assertNotNull(cache.get("valid"));
        when(clock.instant()).thenReturn(Instant.EPOCH.plusSeconds(301));
        assertThrows(AuthenticationException.class, () -> cache.get("valid"));
        assertThrows(InvalidTokenException.class, () -> cache.get("valid"));
        when(clock.instant()).thenReturn(Instant.EPOCH.plusSeconds(332));
        assertNotNull(cache.get("valid"));
        assertEquals(4, requests.get());
    }

    @Test
    void checksIssuerAndKeepsResponseBodiesOutOfDiagnostics() throws Exception {
        var rest = mock(RestClient.class);
        var http = mock(HttpClient.class);
        var config = mock(IDPClientConfig.class);
        when(config.getIdpServerUrl()).thenReturn("https://idp.example");
        when(config.getIdpId()).thenReturn("demo");
        when(config.getClientId()).thenReturn("client");
        when(config.getClientSecret()).thenReturn("secret");
        when(config.getScope()).thenReturn("openid");
        var client = new IDPClientImpl(rest, config, "https://app.example/callback", new Gson());
        var discovery = new IDPWellKnownOpenIdConfig();
        discovery.setIssuer("https://other.example");
        when(rest.get(anyString(), eq(IDPWellKnownOpenIdConfig.class))).thenReturn(discovery);
        assertThrows(AuthenticationException.class, client::loadOpenIdConfig);
        discovery.setIssuer("https://idp.example");
        discovery.setTokenEndpoint("https://idp.example/token");
        discovery.setJwksUri("https://idp.example/keys");
        client.loadOpenIdConfig();
        when(rest.getHttpClient()).thenReturn(http);
        var error = new HttpResponse("PRIVATE_MARKER", 503);
        when(http.doPost(anyString(), anyString(), anyMap())).thenReturn(error);
        when(http.doGet(anyString(), anyMap())).thenReturn(error);
        for (var failure : List.of(
                assertThrows(AuthenticationException.class, () -> client.fetchNewTokens("code")),
                assertThrows(AuthenticationException.class, () -> client.fetchRenewedTokens("refresh")),
                assertThrows(AuthenticationException.class, client::loadPublicKeys))) {
            assertTrue(failure.getMessage().contains("503"));
            assertTrue(failure.getMessage().contains("demo"));
            assertFalse(failure.getMessage().contains("PRIVATE_MARKER"));
        }
    }

    private static IDPPublicKeyResponse keys(String... ids) {
        var response = new IDPPublicKeyResponse();
        response.setKeys(List.of(ids).stream().map(id -> {
            var key = new JsonWebKey();
            key.setKeyType("RSA");
            key.setRsaExponent("AQAB");
            key.setRsaModulus("AQAB");
            key.setKeyId(id);
            return key;
        }).toList());
        return response;
    }
}
