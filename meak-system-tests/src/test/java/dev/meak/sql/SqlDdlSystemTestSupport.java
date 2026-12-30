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
import java.time.LocalDate;
import java.util.List;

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

    @Entity("group")
    record Booking(@dev.meak.sql.Column("key") long id, LocalDate date, String order) {}

    @Repository
    interface Bookings extends CrudRepository<Booking, Long> {
        @Insert void insert(Booking booking);
        @Update int update(Booking booking);
    }

    @Test
    void repositoryUsesTheSameReservedIdentifiersAsDdl() {
        var ddl = new DDL(dataSource());
        ddl.dropTableIfExists("group");
        var table = ddl.createTable("group");
        table.addColumn("key").bigint().primaryKey();
        table.addColumn("date").date();
        table.addColumn("order").varchar(40);
        ddl.execute();
        try {
            var bookings = SQLRepositoryProxyFactory.<Bookings>standalone(dataSource()).createProxy(Bookings.class);
            var first = new Booking(1, LocalDate.of(2026, 12, 30), "first");
            var second = new Booking(2, first.date().plusDays(1), "second");
            bookings.insert(first);
            assertThat(bookings.findById(1L)).contains(first);
            var revised = new Booking(1, second.date(), "updated");
            assertThat(bookings.update(revised)).isOne();
            assertThat(bookings.findAll()).containsExactly(revised);
            bookings.save(first);
            bookings.save(second);
            assertThat(bookings.count()).isEqualTo(2);
            assertThat(bookings.findById(1L)).contains(first);
            assertThat(bookings.delete(first)).isTrue();
            assertThat(bookings.deleteById(2L)).isTrue();
            assertThat(bookings.count()).isZero();
        } finally {
            new DDL(dataSource()).dropTable("group").execute();
        }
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

    @Test
    void changesNullabilityAndCanRepeatTheTargetState() throws SQLException {
        var setup = new DDL(dataSource());
        setup.alterTable("tenants").addColumn("team").nullable().varchar(10);
        setup.sql("update tenants set team = 'blue'");
        setup.execute();
        for (boolean nullable : new boolean[]{false, true}) {
            for (int length : new int[]{20, 25}) {
                var change = new DDL(dataSource());
                var column = change.alterTable("tenants").alterColumn("team");
                (nullable ? column.nullable() : column.notNull()).varchar(length);
                change.execute();
                try (var connection = dataSource().getConnection(); var st = connection.createStatement();
                     var rows = st.executeQuery("select team from tenants")) {
                    var meta = rows.getMetaData();
                    assertThat(meta.isNullable(1)).isEqualTo(nullable ? 1 : 0);
                    assertThat(meta.getPrecision(1)).isEqualTo(length);
                }
            }
        }
    }

    @Test
    void enforcesUniquenessOnlyForActiveSessionsAndCleansUp() throws SQLException {
        var setup = new DDL(dataSource());
        setup.dropTableIfExists("sessions");
        var sessions = setup.createTable("sessions");
        sessions.addColumn("game_id").integer().notNull();
        sessions.addColumn("alias").varchar(30).notNull();
        sessions.addColumn("end_time").integer();
        setup.execute();
        String index = "uq_sessions_game_id_alias";
        var create = new DDL(dataSource());
        create.alterTable("sessions").dropIndexIfExists(index)
                .addUniqueIndexWhereNull(index, "end_time", "game_id", "alias");
        create.execute();
        String insert = "insert into sessions(game_id, alias, end_time) values ";
        try (var connection = dataSource().getConnection(); var st = connection.createStatement()) {
            try (var rows = st.executeQuery("select * from sessions")) {
                assertThat(rows.getMetaData().getColumnCount()).isEqualTo(3);
            }
            st.executeUpdate(insert + "(1, 'Ada', null)");
            st.executeUpdate(insert + "(2, 'Ada', null)");
            st.executeUpdate(insert + "(1, 'Ben', null)");
            for (int i = 0; i < 3; i++) st.executeUpdate(insert + "(1, 'Ada', 1)");
            assertThatThrownBy(() -> st.executeUpdate(insert + "(1, 'Ada', null)"))
                    .isInstanceOf(SQLException.class).matches(e -> ((SQLException) e).getSQLState().startsWith("23"));
            st.executeUpdate("update sessions set end_time = 2 where end_time is null");
            st.executeUpdate(insert + "(1, 'Ada', null)");
        }
        var drop = new DDL(dataSource());
        drop.alterTable("sessions").dropIndex(index);
        drop.execute();
        create.execute();
        var cleanup = new DDL(dataSource());
        cleanup.alterTable("sessions").dropIndexIfExists(index);
        cleanup.execute();
        cleanup.execute();
        try (var connection = dataSource().getConnection(); var st = connection.createStatement()) {
            st.executeUpdate(insert + "(1, 'Ada', null)");
            assertThat(indexExists(connection.getMetaData(), "sessions", index)).isFalse();
            if (List.of("H2", "MariaDB").contains(connection.getMetaData().getDatabaseProductName())) {
                String schema = connection.getMetaData().getDatabaseProductName().equals("H2") ? "current_schema" : "database()";
                try (var rows = st.executeQuery("select count(*) from information_schema.columns "
                        + "where upper(table_name) = 'SESSIONS' and table_schema = " + schema)) {
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getInt(1)).isEqualTo(3);
                }
            }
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
