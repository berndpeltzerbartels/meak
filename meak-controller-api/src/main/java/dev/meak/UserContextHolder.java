package dev.meak;

import java.time.ZoneId;
import java.util.Locale;
import java.util.Set;

final class UserContextHolder {

    private static final UserContext ANONYMOUS = new EmptyUserContext();

    private UserContextHolder() {
    }

    static UserContext getInstance() {
        var scope = RequestScope.currentScope();
        return scope == null || scope.user == null ? ANONYMOUS : scope.user;
    }

    static void setInstance(UserContext userContext) {
        var scope = RequestScope.currentScope();
        if (scope == null) {
            // Direct controller calls without an HTTP adapter.
            scope = new RequestScope();
            RequestScope.bindScope(scope);
        }
        scope.user = userContext;
    }

    static void clear() {
        var scope = RequestScope.currentScope();
        if (scope != null && scope.getClass() == RequestScope.class) {
            RequestScope.clearScope();
        } else if (scope != null) {
            scope.user = null;
        }
    }

    private static final class EmptyUserContext implements UserContext {

        @Override
        public Locale getLocale() {
            return Locale.getDefault();
        }

        @Override
        public ZoneId getZoneId() {
            return ZoneId.systemDefault();
        }

        @Override
        public String getClientId() {
            return null;
        }

        @Override
        public String getUserId() {
            return null;
        }

        @Override
        public Set<String> getRoles() {
            return Set.of();
        }

        @Override
        public boolean isAuthenticated() {
            return false;
        }
    }
}
