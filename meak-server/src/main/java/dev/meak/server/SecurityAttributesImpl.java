package dev.meak.server;

import lombok.Data;
import dev.meak.auth.token.SecurityAttributes;
import dev.meak.auth.token.TokenStatus;
import dev.meak.auth.token.UserSecurityService;

import java.util.Set;

@Data
public class SecurityAttributesImpl implements SecurityAttributes {

    private final TokenStatus tokenStatus;
    private final UserSecurityService userSecurityService;
    private String userId;
    private Set<String> roles = Set.of();
    private boolean completed;

    public String getUserId() {
        if (!completed) {
            load();
            completed = true;
        }
        return userId;
    }

    public Set<String> getRoles() {
        if (!completed) {
            load();
            completed = true;
        }
        return roles;
    }

    private void load() {
        userSecurityService.update(tokenStatus, this);
    }

}
