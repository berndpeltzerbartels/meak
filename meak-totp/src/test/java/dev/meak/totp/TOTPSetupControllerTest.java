package dev.meak.totp;

import dev.meak.UserContext;
import dev.meak.auth.LocalCredentialService;
import dev.meak.context.AppContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TOTPSetupControllerTest {

    private AppContext context;
    private TOTPSetupController controller;

    @BeforeEach
    void setUp() {
        System.setProperty("meak.totp.encryption-key", "setup-controller-test-key");
        System.setProperty("meak.totp.issuer", "MEAK Setup Controller Test");
        context = AppContext.builder()
                .withMeak()
                .withPackage("dev.meak.totp")
                .withSingletonClass(Credentials.class)
                .withSingletonClass(Store.class)
                .build();
        controller = context.getSingleton(TOTPSetupController.class);
    }

    @AfterEach
    void tearDown() {
        System.clearProperty("meak.totp.encryption-key");
        System.clearProperty("meak.totp.issuer");
    }

    @Test
    void existingEnrollmentCannotBeDisplayedAgainWithPasswordAlone() {
        assertThat(controller.setup(credentials("alice"), userContext()).isHasQrCode()).isTrue();
        var again = controller.setup(credentials("alice"), userContext());
        assertThat(again.isHasError()).isTrue();
        assertThat(again.getQrCodeDataUrl()).isNull();
    }

    @Test
    void freshPageModelDoesNotExposePreviousQrCode() {
        TOTPSetupResult alice = controller.setup(credentials("alice"), userContext());

        assertThat(alice.isHasQrCode()).isTrue();
        assertThat(alice.getQrCodeDataUrl()).isNotBlank();

        TOTPSetupResult freshPageModel = controller.setupResult();

        assertThat(freshPageModel.isHasQrCode()).isFalse();
        assertThat(freshPageModel.getQrCodeDataUrl()).isNull();
        assertThat(freshPageModel.getUserId()).isNull();
    }

    @Test
    void setupForDifferentUserReplacesTheQrCodeResult() {
        TOTPSetupResult alice = controller.setup(credentials("alice"), userContext());
        TOTPSetupResult bob = controller.setup(credentials("bob"), userContext());

        assertThat(bob.isHasQrCode()).isTrue();
        assertThat(bob.getUserId()).isEqualTo("bob");
        assertThat(bob.getQrCodeDataUrl()).isNotEqualTo(alice.getQrCodeDataUrl());
        assertThat(bob.getQrCodeDataUrl()).doesNotContain("alice");
    }

    @Test
    void invalidCredentialsDoNotExposeAnyQrCode() {
        TOTPSetupResult result = controller.setup(credentials("alice", "wrong"), userContext());

        assertThat(result.isHasError()).isTrue();
        assertThat(result.isHasQrCode()).isFalse();
        assertThat(result.getQrCodeDataUrl()).isNull();
        assertThat(result.getUserId()).isNull();
    }

    private TOTPSetupCredentials credentials(String username) {
        return credentials(username, "secret");
    }

    private TOTPSetupCredentials credentials(String username, String password) {
        var credentials = new TOTPSetupCredentials();
        credentials.setUsername(username);
        credentials.setPassword(password);
        return credentials;
    }

    private UserContext userContext() {
        return new UserContext() {
            @Override
            public Locale getLocale() {
                return Locale.ROOT;
            }

            @Override
            public java.time.ZoneId getZoneId() {
                return java.time.ZoneOffset.UTC;
            }

            @Override
            public String getClientId() {
                return "client";
            }

            @Override
            public String getUserId() {
                return null;
            }

            @Override
            public Set<String> getRoles() {
                return Set.of();
            }

            @Override
            public boolean isAuthenticated() {
                return false;
            }
        };
    }

    static class Credentials implements LocalCredentialService {
        @Override
        public boolean validateCredentials(String userId, String password) {
            return Set.of("alice", "bob").contains(userId) && "secret".equals(password);
        }

        @Override
        public void setPassword(String userId, String password) {
        }

        @Override
        public boolean needsRehash(String userId) {
            return false;
        }
    }

    static class Store implements TOTPStore {
        private final Map<String, String> secrets = new HashMap<>();
        private final Map<String, Long> acceptedSteps = new HashMap<>();

        @Override
        public Optional<String> getEncryptedSecret(String userId) {
            return Optional.ofNullable(secrets.get(userId));
        }

        @Override
        public void saveEncryptedSecret(String userId, String encryptedSecret) {
            secrets.put(userId, encryptedSecret);
        }

        @Override
        public OptionalLong getLastAcceptedTimeStep(String userId) {
            Long step = acceptedSteps.get(userId);
            return step == null ? OptionalLong.empty() : OptionalLong.of(step);
        }

        @Override
        public void saveLastAcceptedTimeStep(String userId, long timeStep) {
            acceptedSteps.put(userId, timeStep);
        }
    }
}
