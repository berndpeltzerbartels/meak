package dev.meak.auth;

import lombok.RequiredArgsConstructor;
import dev.meak.auth.idp.ExternalIDPServices;
import dev.meak.context.AppContext;
import dev.meak.context.Component;
import dev.meak.http.ControllerExceptionHandler;
import dev.meak.http.ResponseEntity;

import java.lang.reflect.Method;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
class AccessForbiddenExceptionHandler implements ControllerExceptionHandler<AccessForbiddenException> {

    private final ExternalIDPServices externalIDPServices;
    private final AppContext appContext;

    @Override
    public ResponseEntity<?> handleException(Method method, Object[] args, AccessForbiddenException exception) {
        return ResponseEntity.status(401)
                .addHeader("Location", loginUrl(exception.getUrl()))
                .body("Authentication failed: " + exception.getMessage());
    }

    private String loginUrl(String url) {
        if (externalIDPServices.getExternalIDPServices().size() == 1 && !hasLocalLogin()) {
            // If exactly one external IDP service is available and local login is not available,
            // we redirect to the login URL of that service
            var service = externalIDPServices.getExternalIDPServices().iterator().next();
            return service.createLoginUrl(url);
        }
        // If multiple IDP services are available or local login is present, we redirect to the default login page.
        // This allows the user to choose which IDP to use for authentication or use a local login.
        return "/login.html?redirect_uri=" + URLEncoder.encode(url, StandardCharsets.UTF_8);
    }

    private boolean hasLocalLogin() {
        return appContext.getOptionalSingleton(LocalCredentialService.class).isPresent();
    }
}
