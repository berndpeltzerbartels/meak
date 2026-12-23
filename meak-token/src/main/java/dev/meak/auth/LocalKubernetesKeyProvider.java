// LocalKubernetesKeyProvider.java
package dev.meak.auth;

import java.io.File;
import java.nio.file.Files;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;

public class LocalKubernetesKeyProvider implements LocalKeyProvider {
    private final String secretMountPath;
    private final List<String> keyIds = new ArrayList<>();
    private final Map<String, KeyPair> keyPairMap = new HashMap<>();
    private final String activeKeyId;

    public LocalKubernetesKeyProvider(String secretMountPath) {
        this(secretMountPath, null);
    }

    public LocalKubernetesKeyProvider(String secretMountPath, String activeKeyId) {
        this.secretMountPath = secretMountPath;
        init();
        this.activeKeyId = requireSigningKey(activeKeyId == null ? LocalKeyProvider.super.signingKeyId() : activeKeyId);
    }

    private void init() {
        File dir = new File(secretMountPath);
        if (!dir.exists() || !dir.isDirectory()) {
            throw new IllegalStateException("Secret mount path not found: " + secretMountPath);
        }
        // Ignore Kubernetes projection symlinks such as ..data. Retired keys only need a .pub file.
        List<String> ids = Arrays.stream(Objects.requireNonNull(dir.listFiles()))
                .map(File::getName)
                .filter(name -> !name.startsWith(".") && name.endsWith(".pub"))
                .map(name -> name.substring(0, name.length() - 4))
                .toList();
        for (String keyId : ids) {
            try {
                byte[] pubBytes = Files.readAllBytes(new File(dir, keyId + ".pub").toPath());
                var privateFile = dir.toPath().resolve(keyId + ".key");
                KeyFactory kf = KeyFactory.getInstance("RSA");
                PublicKey pub = kf.generatePublic(new X509EncodedKeySpec(pubBytes));
                PrivateKey priv = Files.exists(privateFile)
                        ? kf.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(privateFile))) : null;
                keyPairMap.put(keyId, new KeyPair(pub, priv));
                keyIds.add(keyId);
            } catch (Exception e) {
                throw new IllegalStateException("Error loading key " + keyId, e);
            }
        }
    }

    @Override
    public KeyPair getKeyPair(String keyId) {
        return keyPairMap.get(keyId);
    }

    @Override
    public Collection<String> getKeyIds() {
        return Collections.unmodifiableList(keyIds);
    }

    @Override
    public String signingKeyId() {
        return activeKeyId;
    }
}