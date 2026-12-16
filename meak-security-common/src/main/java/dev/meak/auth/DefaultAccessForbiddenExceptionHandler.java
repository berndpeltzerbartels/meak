package dev.meak.auth;

import dev.meak.context.DefaultComponent;
import dev.meak.http.ControllerExceptionHandler;
import dev.meak.http.ResponseEntity;

import java.lang.reflect.Method;

@DefaultComponent
class DefaultAccessForbiddenExceptionHandler implements ControllerExceptionHandler<AccessForbiddenException> {
    @Override
    public ResponseEntity<?> handleException(Method method, Object[] args, AccessForbiddenException exception) {
        return ResponseEntity.status(401).body("Authentication failed: " + exception.getMessage());
    }
}
