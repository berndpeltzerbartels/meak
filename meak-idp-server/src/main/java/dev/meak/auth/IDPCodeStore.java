package dev.meak.auth;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.meak.context.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Component
public class IDPCodeStore {

    private final Duration expiry = Duration.ofMinutes(15);

    private final Cache<String, String> codeToUserId = CacheBuilder.newBuilder()
            .expireAfterWrite(expiry.toMinutes(), TimeUnit.MINUTES)
            .build();

    public void store(String code, String userId) { // TODO Duration, here ?
        codeToUserId.put(code, userId);
    }

    public String getUserIdForCode(String code) {
        return codeToUserId.getIfPresent(code);
    }

    public String consume(String code) {
        return codeToUserId.asMap().remove(code);
    }

    public void invalidate(String code) {
        codeToUserId.invalidate(code);
    }
}
