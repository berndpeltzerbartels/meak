package dev.meak.security;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.event.Level;
import dev.meak.Page;
import dev.meak.UserContext;
import dev.meak.auth.AuthenticationException;
import dev.meak.auth.AuthorizationException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;


@Slf4j
public class SecurityUtil {

    public static String createRandomKey(int length) {
        byte[] keyBytes = new byte[length];
        new SecureRandom().nextBytes(keyBytes);
        return Base64.getEncoder().withoutPadding().encodeToString(keyBytes);
    }

    public static String signHmacSHA256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] hmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hmac);
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute HMAC", e);
        }
    }

    public static boolean secureEquals(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    public static String encodeBase64UrlSafe(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    public static byte[] decodeBase64UrlSafe(String value) {
        int paddingNeeded = (4 - (value.length() % 4)) % 4;
        value += "=".repeat(paddingNeeded);
        try {
            return Base64.getUrlDecoder().decode(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid Base64 URL safe string", e);
        }
    }

    public static void checkRoles(Method method, UserContext userContext) {
        checkRoles(method, roles(userContext), authenticated(userContext));
    }

    private static void checkRoles(Method method, Set<String> presentRoles, boolean authenticated) {
        var roleRequirement = getRoleRequirement(method);
        if (!roleRequirement.hasAnyRequirement()) {
            return;
        }
        if (!roleRequirement.isSatisfiedBy(presentRoles, authenticated)) {
            denyAccess(authenticated, presentRoles, "method: " + method.toGenericString(), roleRequirement, Level.WARN);
        }
    }

    public static void checkRoles(Class<?> c, UserContext userContext) {
        checkRoles(c, roles(userContext), authenticated(userContext));
    }

    private static void checkRoles(Class<?> c, Set<String> presentRoles, boolean authenticated) {
        var controllerRoles = RoleRequirement.getControllerRoles(c);
        var roleRequirement = new RoleRequirement(RoleRequirement.hasControllerAuthenticationAnnotation(c), controllerRoles, false, Collections.emptySet(), false, Collections.emptySet());
        if (!roleRequirement.hasAnyRequirement()) {
            return;
        }
        if (!roleRequirement.isSatisfiedBy(presentRoles, authenticated)) {
            boolean loginRequired = !authenticated && controllerRoles.isEmpty() && c.isAnnotationPresent(Page.class);
            denyAccess(authenticated, presentRoles, "class: " + c.getName(), roleRequirement,
                    loginRequired ? Level.DEBUG : Level.WARN);
        }
    }

    private static void denyAccess(boolean authenticated, Set<String> presentRoles, String target,
                                   RoleRequirement roleRequirement, Level level) {
        log.atLevel(level).log("meak-security-denied: target={} authenticated={} presentRoles={} required={}",
                target, authenticated, presentRoles, roleRequirement);
        if (!authenticated && roleRequirement.hasAuthenticationRequirement()) {
            throw new AuthenticationException("User is not authenticated for " + target + ". Required: " + roleRequirement);
        }
        throw new AuthorizationException("User does not have required roles for " + target + ". Required: " + roleRequirement);
    }

    public static RoleRequirement getRoleRequirement(Method method) {
        return RoleRequirement.forMethod(method);
    }

    private static Set<String> roles(UserContext userContext) {
        if (userContext == null || userContext.getRoles() == null) {
            return Collections.emptySet();
        }
        return userContext.getRoles();
    }

    private static boolean authenticated(UserContext userContext) {
        return userContext != null && userContext.isAuthenticated();
    }

    @Deprecated
    public static Set<String> getRequiredRoles(Method method) {
        var roleRequirement = getRoleRequirement(method);
        var allRoles = new HashSet<String>();
        allRoles.addAll(roleRequirement.getControllerRoles());
        allRoles.addAll(roleRequirement.getMethodRoles());
        allRoles.addAll(roleRequirement.getParameterRoles());
        return allRoles;
    }

    @Deprecated
    public static Set<String> getRequiredRoles(Class<?> c) {
        return RoleRequirement.getControllerRoles(c);
    }
}
