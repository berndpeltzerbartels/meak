package dev.meak.auth;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.meak.context.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Component
public class IDPCodeStore {

    private final Duration expiry = Duration.ofMinutes(15);

    record Grant(String userId, String clientId, String redirectUri, String nonce) {}

    private final Cache<String, Grant> grants = CacheBuilder.newBuilder()
            .expireAfterWrite(expiry.toMinutes(), TimeUnit.MINUTES)
            .build();

    void store(String code, Grant grant) {
        grants.put(code, grant);
    }

    Grant consume(String code) {
        return grants.asMap().remove(code);
    }

    public void invalidate(String code) {
        grants.invalidate(code);
    }
}
