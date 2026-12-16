package dev.meak.server;

import dev.meak.context.Component;
import dev.meak.context.DefaultComponent;

/**
 * Default (no-op) implementation of {@link ComponentHostResolver}.
 * <p>
 * Active whenever {@code meak-distributed} is <em>not</em> on the classpath.
 * Always returns {@code null}, meaning every component is served from the same
 * origin as the main application – the JavaScript client uses relative URLs.
 * <p>
 * When {@code meak-distributed} is added as a dependency, the browser discovers
 * remote hosts from that module and fills these host values while merging the
 * remote client configs.
 */
@Component
@DefaultComponent
class NoOpComponentHostResolver implements ComponentHostResolver {

    @Override
    public String getFrontletHost(String frontletId) {
        return null;
    }

    @Override
    public String getPageHost(String normalizedPath) {
        return null;
    }
}
