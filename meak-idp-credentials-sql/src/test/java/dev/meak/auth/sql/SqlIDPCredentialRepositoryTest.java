package dev.meak.auth.sql;

import dev.meak.auth.AccessTokenClaims;
import dev.meak.auth.IDPClientInfo;
import dev.meak.auth.IDPCredentialService;
import dev.meak.auth.IDPService;
import dev.meak.auth.IDPUserInfo;
import dev.meak.auth.IDTokenClaims;
import java.util.Optional;
import dev.meak.auth.Password4jIDPCredentialService;
import dev.meak.context.AppContext;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SqlIDPCredentialRepositoryTest {

    // The SQL starter includes the IDP server. Account data still belongs to the application.
    static class EmptyDirectory implements IDPService {
        public Optional<IDPUserInfo> userAccount(String id) { return Optional.empty(); }
        public Optional<AccessTokenClaims> accessTokenClaims(String id) { return Optional.empty(); }
        public Optional<IDTokenClaims> idTokenClaims(String id) { return Optional.empty(); }
        public Optional<IDPClientInfo> findClientInfo(String id) { return Optional.empty(); }
    }

    @Test
    void storesHashedIDPCredentialsInSql() {
        var dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:idp-credentials-test;DB_CLOSE_DELAY=-1");

        AppContext context = AppContext.builder()
                .withMeak()
                .withPackage("dev.meak.sql")
                .withPackage("dev.meak.auth.sql")
                .withSingletonClass(Password4jIDPCredentialService.class)
                .withSingleton(dataSource)
                .withSingleton(new EmptyDirectory())
                .build();

        IDPCredentialService credentialService = context.getSingleton(Password4jIDPCredentialService.class);

        credentialService.setUserPassword("alice", "secret");
        credentialService.setClientSecret("orders-app", "orders-secret");

        assertThat(credentialService.validateUserCredentials("alice", "secret")).isTrue();
        assertThat(credentialService.validateUserCredentials("alice", "wrong")).isFalse();
        assertThat(credentialService.validateClientSecret("orders-app", "orders-secret")).isTrue();
        assertThat(credentialService.validateClientSecret("orders-app", "wrong")).isFalse();
        assertThat(context.getSingleton(SqlIDPCredentialRepository.class).findUserById("alice"))
                .hasValueSatisfying(credentials -> {
                    assertThat(credentials.getPasswordHash()).startsWith("$argon2id$");
                    assertThat(credentials.getPasswordHash()).doesNotContain("secret");
                });
        assertThat(context.getSingleton(SqlIDPCredentialRepository.class).findClientById("orders-app"))
                .hasValueSatisfying(credentials -> {
                    assertThat(credentials.getClientSecretHash()).startsWith("$argon2id$");
                    assertThat(credentials.getClientSecretHash()).doesNotContain("orders-secret");
                });
    }
}
