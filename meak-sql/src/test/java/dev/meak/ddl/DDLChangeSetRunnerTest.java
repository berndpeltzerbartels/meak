package dev.meak.ddl;

import dev.meak.sql.DataSourceProvider;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DDLChangeSetRunnerTest {

    @ChangeSet("active-sessions")
    static class Sessions {
        @Change("001-index")
        void createIndex(DDL ddl) {
            ddl.alterTable("sessions").dropIndexIfExists("uq_active")
                    .addUniqueIndexWhereNull("uq_active", "end_time", "game_id");
        }

        @Change("002-followup")
        void nextChange(DDL ddl) {
            ddl.createTable("followup").addColumn("id").integer();
        }
    }

    @Test
    void duplicateActiveSessionsAbortMigrationUntilTheDataIsRepaired() throws SQLException {
        var db = dataSource("ddl-active-sessions");
        var runner = runner(db);
        var changes = List.of(new Sessions());
        try (var connection = db.getConnection(); var st = connection.createStatement()) {
            st.execute("create table sessions(game_id integer, end_time integer)");
            st.execute("insert into sessions values (1, null), (1, null)");
            var failure = assertThrows(IllegalStateException.class, () -> runner.run(changes));
            assertEquals("23505", ((SQLException) failure.getCause()).getSQLState());
            assertEquals(0, count(db, "select count(*) from __meak_schema_change"));
            assertEquals(0, count(db, "select count(*) from information_schema.tables where table_name = 'FOLLOWUP'"));
            st.execute("update sessions set end_time = 1");
        }
        runner.run(changes);
        runner.run(changes);
        assertEquals(2, count(db, "select count(*) from __meak_schema_change"));
    }

    @Test
    void runsPrerequisitesFirstAndChangesAlphabetically() throws SQLException {
        BaseSchema.invocations = 0;
        CustomerSchema.invocations = 0;
        var dataSource = dataSource("ddl-changeset-order");
        var runner = runner(dataSource);

        runner.run(List.of(new CustomerSchema(), new BaseSchema()));
        runner.run(List.of(new CustomerSchema(), new BaseSchema()));

        assertEquals(2, count(dataSource, "select count(*) from demo_customer"));
        assertEquals(3, count(dataSource, "select count(*) from __meak_schema_change"));
        assertEquals(2, BaseSchema.invocations);
        assertEquals(1, CustomerSchema.invocations);
    }

    @Test
    void rejectsExecutedChangesThatNoLongerExist() {
        var dataSource = dataSource("ddl-changeset-history");
        var runner = runner(dataSource);
        runner.run(List.of(new BaseSchema()));

        var exception = assertThrows(IllegalStateException.class, () -> runner.run(List.of(new RenamedBaseSchema())));

        assertTrue(exception.getMessage().contains("Executed DDL changes no longer exist"));
        assertTrue(exception.getMessage().contains("base/001-create"));
    }

    @Test
    void independentSetsReuseChangeIdsAndRunOnlyOnce() throws SQLException {
        var db = dataSource("ddl-changeset-roots");
        var runner = runner(db);
        runner.run(List.of(new BaseSchema(), new CustomerSchema()));
        runner.run(List.of(new OtherRootSchema(), new CustomerSchema(), new BaseSchema()));
        runner.run(List.of(new BaseSchema(), new OtherRootSchema(), new CustomerSchema()));
        assertEquals(2, count(db, "select count(*) from demo_customer"));
        assertEquals(4, count(db, "select count(*) from __meak_schema_change"));
        assertEquals(0, count(db, "select count(*) from demo_order"));
    }

    @Test
    void supportsForksAndMultiplePrerequisitesInDeterministicOrder() throws SQLException {
        var sets = List.of(new JoinedSchema(), new SecondChildSchema(), new BaseSchema(), new FirstChildSchema());
        var plan = DDLChangeSetRunner.ChangePlan.create(sets);
        assertEquals(List.of("base", "first-child", "second-child", "all-done"),
                plan.changeSets().stream().map(DDLChangeSetRunner.ChangeSetDescriptor::id).toList());
        for (boolean upgrade : List.of(false, true)) {
            var db = dataSource("ddl-join-" + upgrade);
            var runner = runner(db);
            if (upgrade) runner.run(List.of(new BaseSchema(), new FirstChildSchema()));
            runner.run(sets);
            runner.run(List.of(new FirstChildSchema(), new BaseSchema(), new SecondChildSchema(), new JoinedSchema()));
            assertEquals(5, count(db, "select count(*) from __meak_schema_change"));
            assertEquals(1, count(db, "select count(*) from customer_orders"));
            try (var connection = db.getConnection(); var statement = connection.createStatement()) {
                assertThrows(SQLException.class, () -> statement.executeUpdate(
                        "insert into customer_orders (customer_id) values (999)"));
            }
        }
    }

    @Test
    void rejectsInvalidDependenciesBeforeOpeningDatabase() {
        var runner = new DDLChangeSetRunner(new DataSourceProvider(null) {
            @Override
            public DataSource dataSource() {
                throw new AssertionError("Unexpected database access");
            }
        });
        assertEquals("ChangeSet 'customer' depends on missing ChangeSet 'base'",
                assertThrows(IllegalStateException.class, () -> runner.run(List.of(new CustomerSchema()))).getMessage());
        assertEquals("Cyclic ChangeSet dependency: self -> self",
                assertThrows(IllegalStateException.class, () -> runner.run(List.of(new SelfSchema()))).getMessage());
        assertEquals("Duplicate dependency 'base' in ChangeSet 'duplicate'",
                assertThrows(IllegalStateException.class, () -> runner.run(List.of(new BaseSchema(), new DuplicateDependency()))).getMessage());
        assertEquals("Blank dependency in ChangeSet 'blank'",
                assertThrows(IllegalStateException.class, () -> runner.run(List.of(new BlankDependency()))).getMessage());
    }

    @Test
    void validatesDatabaseNamesAndQuotesReservedIdentifiers() {
        var ddl = new DDL();
        var id = ddl.createTable("orders").addColumn("owner_id").bigint();
        assertThrows(IllegalArgumentException.class, () -> id.foreignKey("customers; drop", "id"));
        assertThrows(IllegalArgumentException.class, () -> id.foreignKey("customers", "id)"));
        assertThrows(IllegalArgumentException.class, () -> id.foreignKey("orders", "id"));
        id.foreignKey("user", "key");
        assertTrue(ddl.statements(SqlDialect.MYSQL).get(0).contains("references `user` (`key`)"));
        assertTrue(ddl.statements(SqlDialect.SQL_SERVER).get(0).contains("references [user] ([key])"));
    }

    @Test
    void rejectsCyclicChangeSetChain() {
        var runner = runner(dataSource("ddl-changeset-cycle"));

        var exception = assertThrows(IllegalStateException.class,
                () -> runner.run(List.of(new CycleASchema(), new CycleBSchema())));

        assertEquals("Cyclic ChangeSet dependency: cycle-a -> cycle-b -> cycle-a", exception.getMessage());
    }

    @Test
    void rejectsDuplicateChangeIdsInSameChangeSet() {
        var runner = runner(dataSource("ddl-changeset-duplicate-change"));

        var exception = assertThrows(IllegalStateException.class, () -> runner.run(List.of(new DuplicateChangeIdSchema())));

        assertTrue(exception.getMessage().contains("Duplicate @Change id"));
    }

    @Test
    void rejectsInvalidChangeMethodSignature() {
        var runner = runner(dataSource("ddl-changeset-signature"));

        var exception = assertThrows(IllegalStateException.class, () -> runner.run(List.of(new InvalidSignatureSchema())));

        assertTrue(exception.getMessage().contains("exactly one DDL parameter"));
    }

    private JdbcDataSource dataSource(String name) {
        var dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1");
        return dataSource;
    }

    private DDLChangeSetRunner runner(DataSource dataSource) {
        return new DDLChangeSetRunner(new DataSourceProvider(dataSource));
    }

    private int count(JdbcDataSource dataSource, String sql) throws SQLException {
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var resultSet = statement.executeQuery(sql)) {
            assertTrue(resultSet.next());
            return resultSet.getInt(1);
        }
    }

    @ChangeSet("base")
    static class BaseSchema {
        static int invocations;

        @Change("002-insert")
        void insert(DDL ddl) {
            invocations++;
            ddl.sql("insert into demo_customer (id, name) values (1, 'Ada')");
        }

        @Change("001-create")
        void create(DDL ddl) {
            invocations++;
            var table = ddl.createTableIfNotExists("demo_customer");
            table.addColumn("id").bigint().primaryKey();
            table.addColumn("name").varchar(100).notNull();
        }
    }

    @ChangeSet(value = "customer", dependsOn = "base")
    static class CustomerSchema {
        static int invocations;

        @Change("001-insert-more")
        void insertMore(DDL ddl) {
            invocations++;
            ddl.sql("insert into demo_customer (id, name) values (2, 'Grace')");
        }
    }

    @ChangeSet("renamed-base")
    static class RenamedBaseSchema {
        @Change("001-create")
        void create(DDL ddl) {
            ddl.sql("select 1");
        }
    }

    @ChangeSet("other-root")
    static class OtherRootSchema {
        @Change("001-create")
        void createOrders(DDL ddl) {
            ddl.createTable("demo_order").addColumn("id").bigint().primaryKey();
        }
    }

    @ChangeSet(value = "first-child", dependsOn = "base")
    static class FirstChildSchema {
        @Change("001-noop")
        void noop(DDL ddl) {
        }
    }

    @ChangeSet(value = "second-child", dependsOn = "base")
    static class SecondChildSchema {
        @Change("001-noop")
        void noop(DDL ddl) {
        }
    }

    @ChangeSet(value = "all-done", dependsOn = {"second-child", "first-child"})
    static class JoinedSchema {
        @Change("001-create")
        void create(DDL ddl) {
            ddl.createTable("customer_orders").addColumn("customer_id").bigint()
                    .foreignKey("demo_customer", "id");
            ddl.sql("insert into customer_orders (customer_id) values (1)");
        }
    }

    @ChangeSet(value = "self", dependsOn = "self")
    static class SelfSchema {}

    @ChangeSet(value = "duplicate", dependsOn = {"base", "base"})
    static class DuplicateDependency {}

    @ChangeSet(value = "blank", dependsOn = " ")
    static class BlankDependency {}

    @ChangeSet(value = "cycle-a", dependsOn = "cycle-b")
    static class CycleASchema {
        @Change("001-noop")
        void noop(DDL ddl) {
        }
    }

    @ChangeSet(value = "cycle-b", dependsOn = "cycle-a")
    static class CycleBSchema {
        @Change("001-noop")
        void noop(DDL ddl) {
        }
    }

    @ChangeSet("duplicate-change")
    static class DuplicateChangeIdSchema {
        @Change("001")
        void first(DDL ddl) {
        }

        @Change("001")
        void second(DDL ddl) {
        }
    }

    @ChangeSet("invalid-signature")
    static class InvalidSignatureSchema {
        @Change("001")
        void invalid() {
        }
    }
}
