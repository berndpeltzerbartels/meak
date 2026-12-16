package dev.meak.auth;

import dev.meak.context.Component;
import dev.meak.http.ControllerExceptionHandler;
import dev.meak.http.ResponseEntity;

import java.lang.reflect.Method;

@Component
class AuthenticationExceptionHandler implements ControllerExceptionHandler<AuthenticationException> {
    @Override
    public ResponseEntity<?> handleException(Method method, Object[] args, AuthenticationException exception) {
        return ResponseEntity.status(401)
                .body("Authentication failed: " + exception.getMessage());
    }
}
