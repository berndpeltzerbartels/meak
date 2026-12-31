package dev.meak;

/**
 * Shared storage for the current transport request and its user.
 * Kept in the controller API so it does not depend on an HTTP adapter.
 */
public class RequestScope {
    private static final ThreadLocal<RequestScope> CURRENT = new ThreadLocal<>();
    UserContext user;

    protected RequestScope() {}

    protected static RequestScope currentScope() {
        return CURRENT.get();
    }

    protected static void bindScope(RequestScope scope) {
        CURRENT.set(scope);
    }

    protected static void clearScope() {
        CURRENT.remove();
    }
}
