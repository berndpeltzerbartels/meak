package dev.meak.systemtests.smoke;

import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import dev.meak.context.AppContext;
import dev.meak.sql.DataSourceProvider;
import dev.meak.sql.DriverManagerDataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MariaDBContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class MeakContextDatabaseSmokeTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static final MariaDBContainer<?> MARIADB = new MariaDBContainer<>("mariadb:11.4");

    @Container
    static final MongoDBContainer MONGODB = new MongoDBContainer("mongo:7.0");

    private static DataSource postgresDataSource;
    private static DataSource mariaDbDataSource;
    private static MongoDatabase mongoDatabase;

    @BeforeAll
    static void createDatabases() {
        postgresDataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(),
                POSTGRES.getUsername(),
                POSTGRES.getPassword());
        mariaDbDataSource = new DriverManagerDataSource(
                MARIADB.getJdbcUrl(), MARIADB.getUsername(), MARIADB.getPassword());
        mongoDatabase = MongoClients.create(MONGODB.getReplicaSetUrl()).getDatabase("meak_context_smoke");
    }

    @Test
    void meakContextUsesPostgresRepository() {
        AppContext context = sqlContext(postgresDataSource);

        assertThat(context.getSingleton(SqlSmokeRepository.class).one()).isEqualTo(1);
    }

    @Test
    void meakContextUsesMariaDbRepository() {
        AppContext context = sqlContext(mariaDbDataSource);

        assertThat(context.getSingleton(SqlSmokeRepository.class).one()).isEqualTo(1);
    }

    private AppContext sqlContext(DataSource dataSource) {
        return AppContext.builder()
                .withPackage(getClass().getPackageName())
                .withBasePackageClass(DataSourceProvider.class)
                .withSingleton(dataSource)
                .build();
    }

    @Test
    void meakContextUsesMongoRepository() {
        mongoDatabase.getCollection("smoke").drop();
        AppContext context = AppContext.builder()
                .withPackage(getClass().getPackageName())
                .withSingletonClass("dev.meak.mongodb.MongoRepositoryProxyFactory")
                .withSingleton(mongoDatabase)
                .build();
        MongoSmokeRepository repository = context.getSingleton(MongoSmokeRepository.class);

        repository.save(new SmokeDocument("id-1", "stored"));
        assertThat(repository.findById("id-1")).map(document -> document.value).contains("stored");
    }
}
