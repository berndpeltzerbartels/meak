package dev.meak.totp;

import dev.meak.context.AppContextInitializedEvent;
import dev.meak.context.Component;
import dev.meak.context.EventListener;

@Component
class TOTPStartupValidator {

    private final TOTPConfig config;

    TOTPStartupValidator(TOTPConfig config) {
        this.config = config;
    }

    @EventListener
    void validate(AppContextInitializedEvent event) {
        int storeCount = event.getAppContext().getSingletons(TOTPStore.class).size();
        if (storeCount == 0) {
            throw new IllegalStateException("meak-totp requires exactly one TOTPStore implementation");
        }
        if (storeCount > 1) {
            throw new IllegalStateException("meak-totp requires exactly one TOTPStore implementation, but multiple implementations were found");
        }
        if (config.encryptionKey() == null || config.encryptionKey().isBlank()) {
            throw new IllegalStateException("meak.totp.encryption-key must be configured when meak-totp is used");
        }
    }
}
