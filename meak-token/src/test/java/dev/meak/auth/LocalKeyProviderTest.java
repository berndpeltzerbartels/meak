package dev.meak.auth;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class LocalKeyProviderTest {

    @Test
    void rotatesSigningKeyAndRetainsOnlyPublicMaterialForOldSessions(@TempDir Path dir) throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        for (String id : new String[]{"old", "new"}) {
            var pair = generator.generateKeyPair();
            Files.write(dir.resolve(id + ".pub"), pair.getPublic().getEncoded());
            Files.write(dir.resolve(id + ".key"), pair.getPrivate().getEncoded());
        }
        Files.createDirectory(dir.resolve("..data"));
        var old = new LocalKubernetesKeyProvider(dir.toString(), "old");
        var decoder = new TokenServiceImpl(new Gson());
        var before = new LocalTokenServiceImpl(decoder, old, null, null);
        var claims = new RenewTokenClaims();
        claims.setIssuer("https://example.test");
        claims.setUserId("alice");
        claims.setClientId("client");
        claims.setIssuedAtSeconds(Instant.now().getEpochSecond());
        claims.setExpiresAtSeconds(Instant.now().plusSeconds(600).getEpochSecond());
        var original = before.createToken(claims);
        assertEquals("old", decoder.extractKeyId(original));
        assertEquals("old", decoder.extractKeyId(before.createToken(claims)));

        Files.delete(dir.resolve("old.key"));
        var rotated = new LocalKubernetesKeyProvider(dir.toString(), "new");
        var after = new LocalTokenServiceImpl(decoder, rotated, null, null);
        assertEquals("new", decoder.extractKeyId(after.createToken(claims)));
        assertEquals("alice", after.decodeRenewToken(original).getUserId());
        assertEquals(2, after.getJsonWebKeys().size());
        assertThrows(IllegalStateException.class, () -> new LocalKubernetesKeyProvider(dir.toString(), "old"));
        Files.copy(dir.resolve("new.key"), dir.resolve("old.key"));
        assertThrows(IllegalStateException.class, () -> new LocalKubernetesKeyProvider(dir.toString(), "old"));
        Files.delete(dir.resolve("old.key"));
        Files.delete(dir.resolve("old.pub"));
        var retired = new LocalKubernetesKeyProvider(dir.toString());
        assertEquals(1, retired.getJsonWebKeys().size());
        assertThrows(InvalidTokenException.class, () ->
                new LocalTokenServiceImpl(decoder, retired, null, null).decodeRenewToken(original));
    }

    @Test
    void selectsJksAliasAndRejectsMissingAlias(@TempDir Path dir) throws Exception {
        var file = dir.resolve("keys.jks").toString();
        for (String alias : new String[]{"old", "new"}) {
            var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
                    "-genkeypair", "-alias", alias, "-keyalg", "RSA", "-keysize", "2048",
                    "-dname", "CN=localhost", "-storetype", "JKS", "-keystore", file,
                    "-storepass", "test-only", "-keypass", "test-only").redirectErrorStream(true).start();
            var output = process.getInputStream().readAllBytes();
            assertEquals(0, process.waitFor(), new String(output, java.nio.charset.StandardCharsets.UTF_8));
        }
        var keys = new LocalJavaKeyStoreKeyProvider(file, "test-only", "test-only", "old");
        assertEquals("old", keys.signingKeyId());
        assertEquals(2, keys.getJsonWebKeys().size());
        assertThrows(IllegalStateException.class,
                () -> new LocalJavaKeyStoreKeyProvider(file, "test-only", "test-only", "missing"));
    }
}
