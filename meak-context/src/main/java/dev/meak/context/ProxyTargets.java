package dev.meak.context;

/**
 * Utility methods for framework code that has to inspect the real object behind a MEAK proxy.
 */
public final class ProxyTargets {

    private ProxyTargets() {
    }

    public static Object unwrap(Object value) {
        if (value instanceof MeakProxy proxy) {
            return proxy.meakTarget();
        }
        return value;
    }
}
