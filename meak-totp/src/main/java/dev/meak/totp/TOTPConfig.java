package dev.meak.totp;

import dev.meak.context.ApplicationProperties;
import dev.meak.context.Component;

@Component
class TOTPConfig {

    String issuer() {
        return property("meak.totp.issuer", "meak");
    }

    String encryptionKey() {
        return property("meak.totp.encryption-key", null);
    }

    String registrationUrl() {
        return property("meak.totp.registration-url", "/totp-setup.html");
    }

    private String property(String key, String defaultValue) {
        String systemProperty = System.getProperty(key);
        if (systemProperty != null) {
            return systemProperty;
        }
        return ApplicationProperties.getProperty(key, defaultValue);
    }
}
