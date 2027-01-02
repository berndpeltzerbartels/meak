package dev.meak.security;

import dev.meak.Authenticated;
import dev.meak.Page;
import dev.meak.Roles;
import dev.meak.UserContext;
import dev.meak.auth.AuthenticationException;
import dev.meak.auth.AuthorizationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityUtilAuthenticatedTest {

    @Test
    @ResourceLock(Resources.SYSTEM_ERR)
    void anonymousPageEntryIsQuietButRoleDenialsStillWarn() {
        var output = new ByteArrayOutputStream();
        var original = System.err;
        try (var capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertThatThrownBy(() -> SecurityUtil.checkRoles(MemberPage.class, user(false, Set.of())))
                    .isInstanceOf(AuthenticationException.class);
            assertThatThrownBy(() -> SecurityUtil.checkRoles(AdminPage.class, user(true, Set.of())))
                    .isInstanceOf(AuthorizationException.class);
            assertThatThrownBy(() -> SecurityUtil.checkRoles(AuthenticatedController.class, user(false, Set.of())))
                    .isInstanceOf(AuthenticationException.class);
        } finally {
            System.setErr(original);
        }
        assertThat(output.toString(StandardCharsets.UTF_8))
                .doesNotContain(MemberPage.class.getName())
                .contains("WARN", AdminPage.class.getName(), AuthenticatedController.class.getName());
    }

    @Page("/member")
    @Authenticated
    private static class MemberPage {}

    @Page("/admin")
    @Roles("ADMIN")
    private static class AdminPage {}

    @Test
    void authenticatedClassAllowsLoggedInUserWithoutNamedRoles() {
        assertThatNoException().isThrownBy(() ->
                SecurityUtil.checkRoles(AuthenticatedController.class, user(true, Set.of())));
    }

    @Test
    void authenticatedClassRejectsAnonymousUser() {
        assertThatThrownBy(() -> SecurityUtil.checkRoles(AuthenticatedController.class, user(false, Set.of())))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    void rolesWinWhenClassHasAuthenticatedAndRoles() {
        assertThatNoException().isThrownBy(() ->
                SecurityUtil.checkRoles(AuthenticatedAdminController.class, user(true, Set.of("ADMIN"))));

        assertThatThrownBy(() -> SecurityUtil.checkRoles(AuthenticatedAdminController.class, user(true, Set.of())))
                .isInstanceOf(AuthorizationException.class);

        assertThatThrownBy(() -> SecurityUtil.checkRoles(AuthenticatedAdminController.class, user(false, Set.of("ADMIN"))))
                .isInstanceOf(AuthenticationException.class)
                .isNotInstanceOf(AuthorizationException.class);
    }

    @Test
    void authenticatedMethodAllowsLoggedInUserWithoutNamedRoles() throws NoSuchMethodException {
        Method method = MethodController.class.getDeclaredMethod("authenticatedAction");

        assertThatNoException().isThrownBy(() -> SecurityUtil.checkRoles(method, user(true, Set.of())));
    }

    @Test
    void rolesWinWhenMethodHasAuthenticatedAndRoles() throws NoSuchMethodException {
        Method method = MethodController.class.getDeclaredMethod("authenticatedAdminAction");

        assertThatNoException().isThrownBy(() -> SecurityUtil.checkRoles(method, user(true, Set.of("ADMIN"))));

        assertThatThrownBy(() -> SecurityUtil.checkRoles(method, user(true, Set.of())))
                .isInstanceOf(AuthorizationException.class);

        assertThatThrownBy(() -> SecurityUtil.checkRoles(method, user(false, Set.of("ADMIN"))))
                .isInstanceOf(AuthenticationException.class)
                .isNotInstanceOf(AuthorizationException.class);
    }

    @Test
    void authenticatedDtoRequiresLoggedInUser() throws NoSuchMethodException {
        Method method = DtoController.class.getDeclaredMethod("save", AuthenticatedDto.class);

        assertThatNoException().isThrownBy(() -> SecurityUtil.checkRoles(method, user(true, Set.of())));
        assertThatThrownBy(() -> SecurityUtil.checkRoles(method, user(false, Set.of())))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    void authenticatedParameterRequiresLoggedInUser() throws NoSuchMethodException {
        Method method = ParameterController.class.getDeclaredMethod("save", String.class);

        assertThatNoException().isThrownBy(() -> SecurityUtil.checkRoles(method, user(true, Set.of())));
        assertThatThrownBy(() -> SecurityUtil.checkRoles(method, user(false, Set.of())))
                .isInstanceOf(AuthenticationException.class);
    }

    private static UserContext user(boolean authenticated, Set<String> roles) {
        return new UserContext() {
            @Override
            public String getUserId() {
                return authenticated ? "user" : null;
            }

            @Override
            public Locale getLocale() {
                return Locale.ENGLISH;
            }

            @Override
            public ZoneId getZoneId() {
                return ZoneId.of("UTC");
            }

            @Override
            public String getClientId() {
                return "client";
            }

            @Override
            public boolean isAuthenticated() {
                return authenticated;
            }

            @Override
            public Set<String> getRoles() {
                return roles;
            }
        };
    }

    @Authenticated
    private static class AuthenticatedController {
    }

    @Authenticated
    @Roles("ADMIN")
    private static class AuthenticatedAdminController {
    }

    private static class MethodController {
        @Authenticated
        void authenticatedAction() {
        }

        @Authenticated
        @Roles("ADMIN")
        void authenticatedAdminAction() {
        }
    }

    private static class DtoController {
        void save(AuthenticatedDto dto) {
        }
    }

    private static class ParameterController {
        void save(@Authenticated String value) {
        }
    }

    @Authenticated
    private static class AuthenticatedDto {
    }
}
