package dev.meak.server;

import dev.meak.ImportInstances;

@ImportInstances
public interface RequestFilter {

    void doFilter(ClientRequest request, ServerResponse response, RequestFilterChain filterChain);

    default Priority getPriority() {
        return Priority.NORMAL;
    }
}
