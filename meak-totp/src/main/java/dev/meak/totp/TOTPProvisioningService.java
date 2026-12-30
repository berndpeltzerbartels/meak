package dev.meak.totp;

import dev.meak.context.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
class TOTPProvisioningService {

    private final TOTPStore store;
    private final TOTPSecretEncryption encryption;
    private final TOTPGenerator generator;
    private final TOTPConfig config;

    TOTPProvisioningService(TOTPStore store, TOTPSecretEncryption encryption, TOTPGenerator generator, TOTPConfig config) {
        this.store = store;
        this.encryption = encryption;
        this.generator = generator;
        this.config = config;
    }

    static final class AlreadyEnrolled extends IllegalStateException {}

    private synchronized String enroll(String userId) {
        if (store.getEncryptedSecret(userId).isPresent()) {
            throw new AlreadyEnrolled();
        }
        return createAndStoreSecret(userId);
    }

    String provisioningUri(String userId) {
        String issuer = config.issuer();
        String label = urlEncode(issuer + ":" + userId);
        return "otpauth://totp/" + label
                + "?secret=" + urlEncode(enroll(userId))
                + "&issuer=" + urlEncode(issuer)
                + "&algorithm=SHA1&digits=6&period=" + TOTPGenerator.PERIOD_SECONDS;
    }

    private String createAndStoreSecret(String userId) {
        String secret = generator.createSecret();
        store.saveEncryptedSecret(userId, encryption.encrypt(secret));
        return secret;
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
