package dev.meak.ddl;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DDLTest {

    @Test
    void droppingAnOrdinaryIndexPreservesAnUnmarkedColumnWithTheHelperName() throws SQLException {
        var db = new JdbcDataSource();
        db.setURL("jdbc:h2:mem:ddl-helper-name");
        try (var connection = db.getConnection(); var st = connection.createStatement()) {
            String name = "meak_uq_b812b2889acc35b2a035c21cb27331cb";
            st.execute("create table sessions(id integer, " + name + " integer generated always as (id + 1))");
            st.execute("create index uq_sessions on sessions(id)");
            var ddl = new DDL(db);
            ddl.alterTable("sessions").dropIndex("uq_sessions").dropIndexIfExists("uq_sessions");
            ddl.execute();
            st.execute("insert into sessions(id) values(1)");
            try (var row = st.executeQuery("select " + name + " from sessions")) {
                assertTrue(row.next());
                assertEquals(2, row.getInt(1));
            }
        }
    }

    @Test
    void rendersExplicitNullabilityAndPreservesTypeOnlySyntax() {
        var ddl = new DDL();
        ddl.alterTable("accounts").alterColumn("team").nullable().varchar(20)
                .alterColumn("team").notNull().varchar(20).alterColumn("team").varchar(20);
        String alter = "alter table accounts alter column team ";
        String type = alter + "type varchar(20)";
        for (var dialect : SqlDialect.values()) {
            var sql = ddl.statements(dialect);
            switch (dialect) {
                case H2, POSTGRESQL -> assertEquals(List.of(type,
                        alter + (dialect == SqlDialect.H2 ? "set null" : "drop not null"),
                        type, alter + "set not null", type), sql);
                case MARIADB, MYSQL, SQL_SERVER -> {
                    String change = dialect == SqlDialect.SQL_SERVER ? alter + "nvarchar(20)"
                            : "alter table accounts modify column team varchar(20)";
                    assertEquals(List.of(change + " null", change + " not null", change), sql);
                }
                case ORACLE -> {
                    String change = "alter table accounts modify (team varchar2(20 char)";
                    assertTrue(sql.get(0).contains("if state = 'Y'"));
                    assertTrue(sql.get(0).contains(change + " null)"));
                    assertTrue(sql.get(1).contains("if state = 'N'"));
                    assertTrue(sql.get(1).contains(change + " not null)"));
                    assertEquals(change + ")", sql.get(2));
                }
            }
        }
    }

    @Test
    void rendersConditionalUniqueIndexes() {
        var ddl = new DDL();
        ddl.alterTable("sessions").addUniqueIndexWhereNull("uq_sessions", "end_time", "game_id", "alias");
        String prefix = "create unique index uq_sessions on sessions (";
        String filtered = prefix + "game_id, alias) where end_time is null";
        assertEquals(List.of(filtered), ddl.statements(SqlDialect.POSTGRESQL));
        assertEquals(List.of(filtered), ddl.statements(SqlDialect.SQL_SERVER));
        assertEquals(List.of(prefix + "case when end_time is null then game_id end, case when end_time is null then alias end)"),
                ddl.statements(SqlDialect.ORACLE));
        assertEquals(List.of(prefix + "game_id, alias, (case when end_time is null then 1 end))"), ddl.statements(SqlDialect.MYSQL));
        String helper = "meak_uq_b812b2889acc35b2a035c21cb27331cb";
        String add = "alter table sessions add column " + helper + " integer ";
        String expr = "generated always as (case when end_time is null then 1 end)";
        String marker = " comment 'meak:" + helper + "'";
        String keys = "(game_id, alias, " + helper + ")";
        assertEquals(List.of(add + "invisible " + expr + marker,
                "create unique nulls distinct index uq_sessions on sessions " + keys), ddl.statements(SqlDialect.H2));
        assertEquals(List.of(add + expr + " virtual invisible" + marker + ", add unique index uq_sessions " + keys),
                ddl.statements(SqlDialect.MARIADB));
    }

    @Test
    void requiresPortableIdentifiersAndAtLeastOneKey() {
        var table = new DDL().alterTable("sessions");
        assertThrows(IllegalArgumentException.class, () -> table.addUniqueIndexWhereNull("uq", "ended"));
        assertThrows(IllegalArgumentException.class, () -> table.addUniqueIndexWhereNull("bad name", "ended", "id"));
        assertThrows(IllegalArgumentException.class, () -> table.addUniqueIndexWhereNull("uq", "end time", "id"));
        assertThrows(IllegalArgumentException.class, () -> table.addUniqueIndexWhereNull("uq", "ended", "id", "a,b"));
    }

    @Test
    void rendersCreateTableWithConstraintsAndRawSql() {
        DDL ddl = new DDL();
        Table tenants = ddl.createTableIfNotExists("tenants");
        Column tenantId = tenants.addColumn("id").bigint();
        tenants.addColumn("name").varchar(100).notNull();
        PrimaryKey tenantPk = tenants.setPrimaryKey(tenantId);

        Table users = ddl.createTableIfNotExists("app_users");
        Column userId = users.addColumn("id").bigint().generatedIdentity();
        Column userTenantId = users.addColumn("tenant_id").bigint().notNull();
        Column email = users.addColumn("email").varchar(200).notNull();
        users.setPrimaryKey(userId);
        users.addUniqueConstraint(userTenantId, email);
        users.addIndex("ix_app_users_email", email);
        users.addForeignKey(tenantPk, userTenantId);
        ddl.sql("insert into tenants (id, name) values (1, 'Default')");

        assertEquals(List.of(
                "create table if not exists tenants (id bigint not null, name varchar(100) not null, constraint pk_tenants_id primary key (id))",
                "create table if not exists app_users (id bigint generated by default as identity not null, tenant_id bigint not null, email varchar(200) not null, constraint pk_app_users_id primary key (id), constraint uq_app_users_tenant_id_email unique (tenant_id, email), constraint fk_tenants_app_users_tenant_id foreign key (tenant_id) references tenants (id))",
                "create index ix_app_users_email on app_users (email)",
                "insert into tenants (id, name) values (1, 'Default')"
        ), ddl.statements(SqlDialect.POSTGRESQL));
    }

    @Test
    void rendersMariaDbIdentity() {
        DDL ddl = new DDL();
        Table table = ddl.createTableIfNotExists("items");
        Column id = table.addColumn("id").bigint().generatedIdentity();
        table.setPrimaryKey(id);

        assertEquals(List.of("create table if not exists items (id bigint auto_increment not null, constraint pk_items_id primary key (id))"),
                ddl.statements(SqlDialect.MARIADB));
    }

    @Test
    void rendersFluentColumnTypes() {
        DDL ddl = new DDL();
        Table table = ddl.createTableIfNotExists("items");
        table.addColumn("id").bigint().primaryKey()
                .addColumn("amount").decimal(12, 2).notNull()
                .addColumn("score").integer()
                .addColumn("description").text()
                .addColumn("active").bool()
                .addColumn("created_date").date()
                .addColumn("created_time").time()
                .addColumn("created_at").timestamp()
                .addColumn("raw_amount").decimal();

        assertEquals(List.of(
                "create table if not exists items (id bigint not null, amount decimal(12, 2) not null, score integer, description text, active boolean, created_date date, created_time time, created_at timestamp, raw_amount decimal, constraint pk_items_id primary key (id))"
        ), ddl.statements(SqlDialect.POSTGRESQL));
    }

    @Test
    void rendersFluentColumnConstraints() {
        DDL ddl = new DDL();
        Table table = ddl.createTableIfNotExists("items");
        table.addColumn("id").bigint().primaryKey()
                .addColumn("code").varchar(50).unique()
                .addColumn("name").varchar(100).index("ix_items_name");

        assertEquals(List.of(
                "create table if not exists items (id bigint not null, code varchar(50), name varchar(100), constraint pk_items_id primary key (id), constraint uq_items_code unique (code))",
                "create index ix_items_name on items (name)"
        ), ddl.statements(SqlDialect.POSTGRESQL));
    }

    @Test
    void rendersExplicitIfNotExistsVariants() {
        DDL ddl = new DDL();
        Table table = ddl.createTable("items");
        table.addColumn("id").bigint().primaryKey()
                .addColumn("name").varchar(100).indexIfNotExists("ix_items_name");

        assertEquals(List.of(
                "create table items (id bigint not null, name varchar(100), constraint pk_items_id primary key (id))",
                "create index if not exists ix_items_name on items (name)"
        ), ddl.statements(SqlDialect.POSTGRESQL));
    }

    @Test
    void rejectsInvalidIndexName() {
        DDL ddl = new DDL();
        Table table = ddl.createTable("items");
        Column name = table.addColumn("name").varchar(100);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> table.addIndex("", name));

        assertTrue(exception.getMessage().contains("index name"));
    }

    @Test
    void rendersDropTableVariants() {
        DDL ddl = new DDL();
        ddl.dropTable("items");
        ddl.dropTableIfExists("archive_items");

        assertEquals(List.of(
                "drop table items",
                "drop table if exists archive_items"
        ), ddl.statements(SqlDialect.POSTGRESQL));
    }

    @Test
    void rendersAlterTableStatements() {
        DDL ddl = new DDL();
        ddl.renameTable("old_items", "items");
        ddl.alterTable("items")
                .addColumn("description").text()
                .renameColumn("title", "name")
                .alterColumn("name").varchar(200)
                .dropIndex("ix_items_name")
                .dropUniqueConstraint("code")
                .dropForeignKey("tenants", "tenant_id")
                .dropPrimaryKey("id")
                .dropColumn("obsolete");

        assertEquals(List.of(
                "alter table old_items rename to items",
                "alter table items add column description text",
                "alter table items rename column title to name",
                "alter table items alter column name type varchar(200)",
                "drop index ix_items_name",
                "alter table items drop constraint uq_items_code",
                "alter table items drop constraint fk_tenants_items_tenant_id",
                "alter table items drop constraint pk_items_id",
                "alter table items drop column obsolete"
        ), ddl.statements(SqlDialect.POSTGRESQL));
    }

    @Test
    void rendersMariaDbAlterTableStatements() {
        DDL ddl = new DDL();
        ddl.alterTable("items")
                .alterColumn("name").varchar(200)
                .dropIndex("ix_items_name")
                .dropUniqueConstraint("code")
                .dropForeignKey("tenants", "tenant_id")
                .dropPrimaryKey("id");

        var sql = new java.util.ArrayList<>(ddl.statements(SqlDialect.MARIADB));
        assertTrue(sql.remove(2).contains("column_comment = 'meak:meak_uq_"));
        assertEquals(List.of(
                "alter table items modify column name varchar(200)",
                "drop index ix_items_name on items",
                "drop index uq_items_code on items",
                "alter table items drop foreign key fk_tenants_items_tenant_id",
                "alter table items drop primary key"
        ), sql);
    }

    @Test
    void rendersSingleColumnForeignKeyShortcut() {
        DDL ddl = new DDL();
        Table userTable = ddl.createTableIfNotExists("app_users");
        userTable.addColumn("id").bigint().primaryKey()
                .addColumn("email").varchar(100).unique();
        Table sessionTable = ddl.createTableIfNotExists("sessions");
        sessionTable.addColumn("id").bigint().primaryKey()
                .addColumn("user_id").bigint().foreignKey(userTable.getColumn("id"));

        assertEquals(List.of(
                "create table if not exists app_users (id bigint not null, email varchar(100), constraint pk_app_users_id primary key (id), constraint uq_app_users_email unique (email))",
                "create table if not exists sessions (id bigint not null, user_id bigint, constraint pk_sessions_id primary key (id), constraint fk_app_users_sessions_user_id foreign key (user_id) references app_users (id))"
        ), ddl.statements(SqlDialect.POSTGRESQL));
    }

    @Test
    void rejectsMissingColumnLookup() {
        DDL ddl = new DDL();
        Table table = ddl.createTableIfNotExists("items");
        table.addColumn("id").bigint().primaryKey();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> table.getColumn("missing_id"));

        assertTrue(exception.getMessage().contains("has no column missing_id"));
    }

    @Test
    void rejectsForeignKeyShortcutWhenReferencedColumnIsNotSinglePrimaryKey() {
        DDL ddl = new DDL();
        Table userTable = ddl.createTableIfNotExists("app_users");
        userTable.addColumn("id").bigint().primaryKey()
                .addColumn("email").varchar(100);
        Table sessionTable = ddl.createTableIfNotExists("sessions");
        Column userId = sessionTable.addColumn("user_id").bigint();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> userId.foreignKey(userTable.getColumn("email")));

        assertTrue(exception.getMessage().contains("is not the single-column primary key"));
    }

    @Test
    void executesAgainstH2() throws SQLException {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:ddl-test;DB_CLOSE_DELAY=-1");

        DDL ddl = new DDL(dataSource);
        ddl.dropTableIfExists("app_users");
        ddl.dropTableIfExists("tenants");
        Table tenants = ddl.createTableIfNotExists("tenants");
        Column tenantId = tenants.addColumn("id").bigint();
        tenants.addColumn("name").varchar(100).notNull();
        PrimaryKey tenantPk = tenants.setPrimaryKey(tenantId);
        Table users = ddl.createTableIfNotExists("app_users");
        Column userId = users.addColumn("id").bigint().generatedIdentity();
        Column userTenantId = users.addColumn("tenant_id").bigint().notNull();
        users.addColumn("email").varchar(100).notNull();
        users.setPrimaryKey(userId);
        users.addForeignKey(tenantPk, userTenantId);
        ddl.sql("insert into tenants (id, name) values (1, 'Default')");
        ddl.sql("insert into app_users (tenant_id, email) values (1, 'ada@example.test')");

        ddl.execute();

        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var resultSet = statement.executeQuery("select count(*) from app_users")) {
            assertTrue(resultSet.next());
            assertEquals(1, resultSet.getInt(1));
        }
    }

    @Test
    void canRunCreateTableIfNotExistsTwice() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:ddl-idempotent-test;DB_CLOSE_DELAY=-1");

        DDL firstRun = new DDL(dataSource);
        Table firstTable = firstRun.createTableIfNotExists("items");
        Column firstId = firstTable.addColumn("id").bigint();
        firstTable.addColumn("name").varchar(100).notNull();
        firstTable.setPrimaryKey(firstId);
        firstRun.execute();

        DDL secondRun = new DDL(dataSource);
        Table secondTable = secondRun.createTableIfNotExists("items");
        Column secondId = secondTable.addColumn("id").bigint();
        secondTable.addColumn("name").varchar(100).notNull();
        secondTable.setPrimaryKey(secondId);

        secondRun.execute();
    }

    @Test
    void rejectsDuplicateTableInSameBuilder() {
        DDL ddl = new DDL();
        ddl.createTableIfNotExists("items");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> ddl.createTableIfNotExists("items"));

        assertTrue(exception.getMessage().contains("Duplicate table"));
    }

    @Test
    void rejectsSelfReferencingForeignKey() {
        DDL ddl = new DDL();
        Table table = ddl.createTableIfNotExists("items");
        Column id = table.addColumn("id").bigint();
        PrimaryKey pk = table.setPrimaryKey(id);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> table.addForeignKey(pk, id));

        assertTrue(exception.getMessage().contains("must not reference the same table"));
    }

    @Test
    void rejectsIncompatibleForeignKeyTypes() {
        DDL ddl = new DDL();
        Table parent = ddl.createTableIfNotExists("parents");
        Column parentId = parent.addColumn("id").bigint();
        PrimaryKey parentPk = parent.setPrimaryKey(parentId);
        Table child = ddl.createTableIfNotExists("children");
        Column childParentId = child.addColumn("parent_id").varchar(100);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> child.addForeignKey(parentPk, childParentId));

        assertTrue(exception.getMessage().contains("is not compatible"));
    }

    @Test
    void rejectsForeignKeyColumnFromAnotherTable() {
        DDL ddl = new DDL();
        Table parent = ddl.createTableIfNotExists("parents");
        Column parentId = parent.addColumn("id").bigint();
        PrimaryKey parentPk = parent.setPrimaryKey(parentId);
        Table child = ddl.createTableIfNotExists("children");
        Table other = ddl.createTableIfNotExists("others");
        Column otherParentId = other.addColumn("parent_id").bigint();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> child.addForeignKey(parentPk, otherParentId));

        assertTrue(exception.getMessage().contains("does not belong"));
    }

    @Test
    void rejectsMissingColumnTypeWhenRendering() {
        DDL ddl = new DDL();
        Table table = ddl.createTableIfNotExists("items");
        table.addColumn("id");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> ddl.statements(SqlDialect.H2));

        assertTrue(exception.getMessage().contains("has no type"));
    }

    @Test
    void quotesReservedIdentifiersForPostgresAndMariaDb() {
        DDL ddl = new DDL();
        ddl.dropTableIfExists("user");
        Table table = ddl.createTableIfNotExists("user");
        table.addColumn("id").bigint().primaryKey()
                .addColumn("order").integer();

        assertEquals(List.of(
                "drop table if exists \"user\"",
                "create table if not exists \"user\" (id bigint not null, \"order\" integer, constraint pk_user_id primary key (id))"
        ), ddl.statements(SqlDialect.POSTGRESQL));

        assertEquals(List.of(
                "drop table if exists `user`",
                "create table if not exists `user` (id bigint not null, `order` int, constraint pk_user_id primary key (id))"
        ), ddl.statements(SqlDialect.MARIADB));
    }

    @Test
    void quotesDateAndOrderWithoutQuotingTheDateType() {
        var ddl = new DDL();
        var table = ddl.createTable("bookings");
        table.addColumn("date").date();
        table.addColumn("order").integer();
        for (var dialect : SqlDialect.values()) {
            String columns = switch (dialect) {
                case H2, POSTGRESQL, ORACLE -> "\"date\" date, \"order\" ";
                case MARIADB, MYSQL -> "`date` date, `order` ";
                case SQL_SERVER -> "[date] date, [order] ";
            };
            var sql = ddl.statements(dialect).get(0);
            assertTrue(sql.contains(columns), sql);
        }
    }

    @Test
    void executesReservedIdentifierQuotingAgainstH2() throws SQLException {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:ddl-reserved-identifiers-test;DB_CLOSE_DELAY=-1");

        DDL ddl = new DDL(dataSource);
        ddl.dropTableIfExists("user");
        Table table = ddl.createTableIfNotExists("user");
        table.addColumn("id").bigint().primaryKey()
                .addColumn("order").integer();

        ddl.execute();

        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            assertEquals(1, statement.executeUpdate("insert into \"user\" (id, \"order\") values (1, 7)"));
        }
    }

    @Test
    void executesAlterTableAgainstH2() throws SQLException {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:ddl-alter-table-test;DB_CLOSE_DELAY=-1");

        DDL create = new DDL(dataSource);
        create.dropTableIfExists("renamed_items");
        create.dropTableIfExists("items");
        create.createTable("items")
                .addColumn("id").bigint().primaryKey()
                .addColumn("title").varchar(50)
                .addColumn("obsolete").integer();
        create.execute();

        DDL alter = new DDL(dataSource);
        alter.alterTable("items")
                .addColumn("description").varchar(100)
                .renameColumn("title", "name")
                .alterColumn("name").varchar(200)
                .dropColumn("obsolete")
                .renameTo("renamed_items");
        alter.execute();

        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            assertEquals(1, statement.executeUpdate(
                    "insert into renamed_items (id, name, description) values (1, 'Ada', 'first')"));
            assertThrows(SQLException.class, () -> statement.execute("select obsolete from renamed_items"));
        }

        DDL drop = new DDL(dataSource);
        drop.dropTable("renamed_items");
        drop.execute();

        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            assertThrows(SQLException.class, () -> statement.execute("select * from renamed_items"));
        }
    }
}
