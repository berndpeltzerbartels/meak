package dev.meak.http;

import java.util.Map;

/** Optional runtime bridge. HTTP-only applications without a bridge stay anonymous. */
public interface HttpUserContextInitializer {
    void initialize(HttpRequest request, Map<String, String> cookies);
}
