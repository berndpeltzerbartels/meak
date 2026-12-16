package dev.meak.auth;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Login
@NoArgsConstructor
@AllArgsConstructor
class LoginData {
    private String username;
    private String password;
    private String totpCode;
    private String state;

    String additionalFactorValue(String fieldName) {
        if ("totpCode".equals(fieldName)) {
            return totpCode;
        }
        return null;
    }
}
