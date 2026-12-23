package dev.meak.auth;

import dev.meak.ImportInstances;

import java.security.KeyPair;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.Collection;

@ImportInstances
public interface LocalKeyProvider {

    KeyPair getKeyPair(String keyId);

    default JsonWebKey getJsonWebKey(String keyId) {
        KeyPair keyPair = getKeyPair(keyId);
        if (keyPair == null) return null;
        return createJsonWebKey(keyId, (RSAPublicKey) keyPair.getPublic());
    }

    Collection<String> getKeyIds();

    default Collection<JsonWebKey> getJsonWebKeys() {
        return getKeyIds().stream()
                .map(this::getJsonWebKey)
                .toList();
    }

    /** Select one signing key. All published keys remain available for verification. */
    default String signingKeyId() {
        return getKeyIds().stream().sorted()
                .filter(id -> getKeyPair(id).getPrivate() != null)
                .findFirst().orElseThrow(() -> new IllegalStateException("No signing key available"));
    }

    default String requireSigningKey(String id) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Signing key ID required");
        var key = getKeyPair(id);
        if (key == null || key.getPrivate() == null) {
            throw new IllegalStateException("Active signing key is missing or has no private key: " + id);
        }
        if (!(key.getPublic() instanceof RSAPublicKey pub)
                || !(key.getPrivate() instanceof java.security.interfaces.RSAPrivateKey priv)
                || !pub.getModulus().equals(priv.getModulus())) {
            throw new IllegalStateException("Expected a matching RSA key pair for signing key: " + id);
        }
        return id;
    }

    default JsonWebKey createJsonWebKey(String keyId, RSAPublicKey publicKey) {
        JsonWebKey jwk = new JsonWebKey();
        jwk.setKeyType("RSA");
        jwk.setAlgorithm("RS256");
        jwk.setPublicKeyUse("sig"); // "sig" für Signatur-Verwendung
        jwk.setKeyId(keyId); // Eindeutige Key-ID

        // Modulus und Exponent müssen Base64URL-kodiert sein.
        String n = Base64.getUrlEncoder().withoutPadding().encodeToString(publicKey.getModulus().toByteArray());
        String e = Base64.getUrlEncoder().withoutPadding().encodeToString(publicKey.getPublicExponent().toByteArray());

        jwk.setRsaModulus(n);
        jwk.setRsaExponent(e);

        return jwk;
    }

}