package dev.meak.auth.token;

import dev.meak.context.DefaultComponent;

@DefaultComponent
public class DefaultUserSecurityService implements UserSecurityService {

    @Override
    public void update(TokenStatus tokenStatus, SecurityAttributes securityAttributes) {
        // Default implementation does nothing
        // This can be overridden by subclasses if needed
    }
}
