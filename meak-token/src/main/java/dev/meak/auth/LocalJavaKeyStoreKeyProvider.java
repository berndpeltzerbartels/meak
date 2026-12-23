package dev.meak.auth;

import dev.meak.security.SecurityUtil;

import java.io.FileInputStream;
import java.security.*;
import java.security.cert.Certificate;
import java.util.*;

public class LocalJavaKeyStoreKeyProvider implements LocalKeyProvider {
    private final String keystorePath;
    private final String keystorePassword;
    private final String keyPassword;
    private final List<String> keyIds = new ArrayList<>();
    private final Map<String, KeyPair> keyPairMap = new HashMap<>();
    private final String activeKeyId;

    public LocalJavaKeyStoreKeyProvider(String keystorePath, String keystorePassword, String keyPassword) {
        this(keystorePath, keystorePassword, keyPassword, null);
    }

    public LocalJavaKeyStoreKeyProvider(String keystorePath, String keystorePassword, String keyPassword, String activeKeyId) {
        this.keystorePath = keystorePath;
        this.keystorePassword = keystorePassword;
        this.keyPassword = keyPassword;
        init();
        this.activeKeyId = requireSigningKey(activeKeyId == null ? LocalKeyProvider.super.signingKeyId() : activeKeyId);
    }

    private void init() {
        try (FileInputStream fis = new FileInputStream(keystorePath)) {
            KeyStore ks = KeyStore.getInstance("JKS");
            ks.load(fis, keystorePassword.toCharArray());
            Enumeration<String> aliases = ks.aliases();
            while (aliases.hasMoreElements()) {
                String alias = aliases.nextElement();
                if (ks.isCertificateEntry(alias) && ks.getCertificate(alias).getPublicKey() instanceof java.security.interfaces.RSAPublicKey pub) {
                    keyPairMap.put(alias, new KeyPair(pub, null));
                    keyIds.add(alias);
                } else if (ks.isKeyEntry(alias)) {
                    PrivateKey priv = (PrivateKey) ks.getKey(alias, keyPassword.toCharArray());
                    Certificate cert = ks.getCertificate(alias);
                    PublicKey pub = cert.getPublicKey();
                    keyPairMap.put(alias, new KeyPair(pub, priv));
                    keyIds.add(alias);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Fehler beim Laden des Keystores", e);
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

    public static String generateRandomPassword() {
        return SecurityUtil.createRandomKey(32);
    }
}