package dev.meak.auth.ipdclient;

import dev.meak.auth.AuthenticationException;
import dev.meak.auth.InvalidTokenException;
import dev.meak.auth.JsonWebKey;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** One cache per issuer. Serialize refreshes and limit misses across all key IDs. */
final class SigningKeyCache {
    private final Clock clock;
    private final Supplier<IDPPublicKeyResponse> source;
    private Map<String, JsonWebKey> keys = Map.of();
    private Instant expires = Instant.MIN;
    private Instant retryAfter = Instant.MIN;

    SigningKeyCache(Clock clock, Supplier<IDPPublicKeyResponse> source) {
        this.clock = clock;
        this.source = source;
    }

    synchronized void load() {
        var response = source.get();
        if (response == null || response.getKeys() == null) {
            throw new AuthenticationException("Missing JWKS keys");
        }
        var fresh = new HashMap<String, JsonWebKey>();
        for (var key : response.getKeys()) {
            if (key == null || !"RSA".equals(key.getKeyType())
                    || (key.getPublicKeyUse() != null && !"sig".equals(key.getPublicKeyUse()))
                    || (key.getAlgorithm() != null && !"RS256".equals(key.getAlgorithm()))) continue;
            if (key.getKeyId() == null || key.getKeyId().isBlank() || key.getRsaModulus() == null
                    || key.getRsaExponent() == null || fresh.put(key.getKeyId(), key) != null) {
                throw new AuthenticationException("Missing or ambiguous signing key data");
            }
        }
        keys = Map.copyOf(fresh);
        expires = clock.instant().plusSeconds(300);
    }

    synchronized JsonWebKey get(String kid) {
        if (kid == null || kid.isBlank()) throw new InvalidTokenException("Missing signing key ID");
        var now = clock.instant();
        if ((!now.isBefore(expires) || !keys.containsKey(kid)) && !now.isBefore(retryAfter)) {
            retryAfter = now.plusSeconds(30);
            load();
        }
        if (!clock.instant().isBefore(expires)) throw new InvalidTokenException("Signing keys expired");
        var key = keys.get(kid);
        if (key == null) throw new InvalidTokenException("Unknown signing key");
        return key;
    }
}
