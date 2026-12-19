package dev.meak.context;

import java.util.HashMap;
import java.util.Map;

/** Per-build replacement decisions, independent of the test or mocking framework. */
final class BeanOverrides {
    private final Map<Class<?>, Object> replacements;
    private final Map<Class<?>, String> replaced = new HashMap<>();

    BeanOverrides(Map<Class<?>, Object> replacements) {
        this.replacements = Map.copyOf(replacements);
    }

    boolean replaces(Class<?> type, Object source, boolean fallback) {
        Class<?> match = null;
        for (var requested : replacements.keySet()) {
            if (!requested.isAssignableFrom(type)) continue;
            if (match != null) {
                throw new IllegalStateException("Overlapping overrides for " + type.getName()
                        + ": " + match.getName() + " and " + requested.getName());
            }
            match = requested;
        }
        if (match == null) return false;
        if (!fallback) {
            var previous = replaced.putIfAbsent(match, source.toString());
            if (previous != null) {
                throw new IllegalStateException("Ambiguous override of " + match.getName()
                        + ": " + previous + " and " + source + ". Specify a more concrete type.");
            }
        }
        return true;
    }

    boolean hasReplacements() {
        return !replacements.isEmpty();
    }
}
