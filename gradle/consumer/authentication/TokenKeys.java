import dev.meak.auth.LocalJavaKeyStoreKeyProvider;
import dev.meak.auth.LocalKeyProvider;
import dev.meak.auth.LocalKubernetesKeyProvider;

import dev.meak.auth.idp.ExternalIDPConfig;

// Compile using only meak-authentication, from both Gradle metadata and Maven POMs.
final class TokenKeys {
    ExternalIDPConfig externalProvider;

    LocalKeyProvider fromKeyStore(String path, String password) {
        return new LocalJavaKeyStoreKeyProvider(path, password, password);
    }

    LocalKeyProvider fromSecret(String directory) {
        return new LocalKubernetesKeyProvider(directory);
    }
}
