package dev.meak.sql;

import dev.meak.ddl.DDL;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class MySqlDdlSystemTest extends SqlDdlSystemTestSupport {
    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");

    private static DataSource dataSource;

    @BeforeAll
    static void createDataSource() {
        dataSource = new DriverManagerDataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());
    }

    @Override
    DataSource dataSource() {
        return dataSource;
    }

    @Test
    void conditionalIndexesCanBeCreatedAndDroppedTwice() throws SQLException {
        var create = new DDL(dataSource);
        var table = create.createTableIfNotExists("index_test");
        table.addColumn("id").bigint().generatedIdentity().primaryKey();
        table.addColumn("name").varchar(80).indexIfNotExists("ix_test_name");
        create.execute();
        create.execute();
        assertTrue(hasIndex());
        var drop = new DDL(dataSource);
        drop.alterTable("index_test").dropIndexIfExists("ix_test_name");
        drop.execute();
        drop.execute();
        assertFalse(hasIndex());
    }

    private boolean hasIndex() throws SQLException {
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("show index from index_test where Key_name = 'ix_test_name'")) {
            return result.next();
        }
    }
}
