package dev.meak.sql;

import dev.meak.ddl.Column;
import dev.meak.ddl.ColumnType;
import dev.meak.ddl.DDL;
import dev.meak.ddl.PrimaryKey;
import dev.meak.ddl.Table;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

abstract class SqlDdlSystemTestSupport {

    abstract DataSource dataSource();

    @BeforeEach
    void setUp() {
        DDL ddl = new DDL(dataSource());
        ddl.dropTableIfExists("app_users");
        ddl.dropTableIfExists("tenants");

        Table tenants = ddl.createTableIfNotExists("tenants");
        Column tenantId = tenants.addColumn("id").type(ColumnType.BIGINT);
        tenants.addColumn("name").varchar(100).notNull();
        PrimaryKey tenantPk = tenants.setPrimaryKey(tenantId);

        Table users = ddl.createTableIfNotExists("app_users");
        Column userId = users.addColumn("id").type(ColumnType.BIGINT).generatedIdentity();
        Column userTenantId = users.addColumn("tenant_id").type(ColumnType.BIGINT).notNull();
        Column email = users.addColumn("email").varchar(100).notNull();
        users.setPrimaryKey(userId);
        users.addUniqueConstraint(userTenantId, email);
        users.addIndex("ix_app_users_email", email);
        users.addForeignKey(tenantPk, userTenantId);
        ddl.sql("insert into tenants (id, name) values (1, 'Default')");
        ddl.execute();
    }

    @Test
    void createsSchemaWithForeignKeyAndUniqueConstraint() throws SQLException {
        try (var connection = dataSource().getConnection();
             var statement = connection.createStatement()) {
            assertThat(statement.executeUpdate("insert into app_users (tenant_id, email) values (1, 'ada@example.test')"))
                    .isEqualTo(1);

            assertThatThrownBy(() -> statement.executeUpdate("insert into app_users (tenant_id, email) values (999, 'grace@example.test')"))
                    .isInstanceOf(SQLException.class);

            assertThatThrownBy(() -> statement.executeUpdate("insert into app_users (tenant_id, email) values (1, 'ada@example.test')"))
                    .isInstanceOf(SQLException.class);
        }
    }

    @Test
    void referencesExistingTableByDatabaseNames() throws SQLException {
        var ddl = new DDL(dataSource());
        ddl.createTable("tenant_notes").addColumn("tenant_id").bigint().notNull().foreignKey("tenants", "id");
        ddl.execute();
        try (var connection = dataSource().getConnection(); var statement = connection.createStatement()) {
            assertThat(statement.executeUpdate("insert into tenant_notes (tenant_id) values (1)")).isEqualTo(1);
            assertThatThrownBy(() -> statement.executeUpdate("insert into tenant_notes (tenant_id) values (999)"))
                    .isInstanceOf(SQLException.class);
        } finally {
            var cleanup = new DDL(dataSource());
            cleanup.dropTable("tenant_notes");
            cleanup.execute();
        }
    }

    @Test
    void executesRawSqlStatements() throws SQLException {
        DDL ddl = new DDL(dataSource());
        ddl.sql("insert into app_users (tenant_id, email) values (1, 'raw@example.test')");

        ddl.execute();

        try (var connection = dataSource().getConnection();
             var statement = connection.createStatement();
             var resultSet = statement.executeQuery("select count(*) from app_users where email = 'raw@example.test'")) {
            assertThat(resultSet.next()).isTrue();
            assertThat(resultSet.getInt(1)).isEqualTo(1);
        }
    }

    @Test
    void dropsNamedIndex() throws SQLException {
        DDL ddl = new DDL(dataSource());
        ddl.alterTable("app_users").dropIndex("ix_app_users_email");

        ddl.execute();

        try (var connection = dataSource().getConnection()) {
            assertThat(indexExists(connection.getMetaData(), "app_users", "ix_app_users_email")).isFalse();
        }
    }

    private boolean indexExists(java.sql.DatabaseMetaData metaData, String tableName, String indexName) throws SQLException {
        try (var resultSet = metaData.getIndexInfo(null, null, tableName, false, false)) {
            while (resultSet.next()) {
                String foundIndexName = resultSet.getString("INDEX_NAME");
                if (foundIndexName != null && foundIndexName.equalsIgnoreCase(indexName)) {
                    return true;
                }
            }
        }
        try (var resultSet = metaData.getIndexInfo(null, null, tableName.toUpperCase(), false, false)) {
            while (resultSet.next()) {
                String foundIndexName = resultSet.getString("INDEX_NAME");
                if (foundIndexName != null && foundIndexName.equalsIgnoreCase(indexName)) {
                    return true;
                }
            }
        }
        return false;
    }
}
