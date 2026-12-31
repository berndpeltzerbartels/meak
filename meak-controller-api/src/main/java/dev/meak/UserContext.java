package dev.meak;

import java.time.ZoneId;
import java.util.Locale;
import java.util.Set;

/**
 * Provides request-local information about the current browser client and, when authentication is active, the current
 * user. MEAK HTTP controllers can declare this type as a method parameter. On a public endpoint,
 * an anonymous user has no user ID and an empty role set. Do not retain the context after the call.
 */
public interface UserContext {

    String CONTEXT_KEY = "userContext";

    Locale getLocale();

    ZoneId getZoneId();

    String getClientId();

    String getUserId();

    Set<String> getRoles();

    boolean isAuthenticated();

    static UserContext getInstance() {
        return UserContextHolder.getInstance();
    }

    static void clear() {
        UserContextHolder.clear();
    }
}
