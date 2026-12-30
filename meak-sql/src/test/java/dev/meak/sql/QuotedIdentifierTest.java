package dev.meak.sql;

import dev.meak.ddl.DDL;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuotedIdentifierTest {
    private final JdbcDataSource source = new JdbcDataSource();

    @Entity("user")
    record Entry(@Column("key") Long id, LocalDate date, int order) {}

    @Repository
    interface Entries extends CrudRepository<Entry, Long> {
        @Insert Entry insert(Entry row);
        @Update int update(Entry row);
        @Select("select count(*) from \"user\" where \"order\" = {order}")
        long occurrences(@Param("order") int order);
    }

    @Test
    void reservedTableGeneratedKeyAndColumnsRoundTrip() {
        source.setURL("jdbc:h2:mem:quoted_entry;DB_CLOSE_DELAY=-1");
        var ddl = new DDL(source);
        var table = ddl.createTable("user");
        table.addColumn("key").bigint().generatedIdentity().primaryKey();
        table.addColumn("date").date();
        table.addColumn("order").integer();
        ddl.execute();

        var repo = SQLRepositoryProxyFactory.<Entries>standalone(source).createProxy(Entries.class);
        var first = repo.insert(new Entry(null, LocalDate.of(2026, 12, 30), 1));
        assertNotNull(first.id());
        assertEquals(first, repo.findById(first.id()).orElseThrow());
        var changed = new Entry(first.id(), first.date().plusDays(1), 2);
        assertEquals(1, repo.update(changed));
        assertEquals(List.of(changed), repo.findAll());
        repo.save(first);
        assertEquals(1, repo.occurrences(1));
        var second = repo.save(new Entry(null, first.date(), 3));
        assertEquals(2, repo.count());
        assertTrue(repo.delete(first));
        assertTrue(repo.deleteById(second.id()));
        assertEquals(0, repo.count());
    }

    @Entity("entries")
    record Legacy(long id, LocalDate date) {}

    @Repository
    interface LegacyRepository extends CrudRepository<Legacy, Long> {}

    @Test
    void existingUnquotedDateKeepsItsDatabaseCase() throws SQLException {
        source.setURL("jdbc:h2:mem:legacy_date;DB_CLOSE_DELAY=-1");
        try (var connection = source.getConnection(); var statement = connection.createStatement()) {
            statement.execute("create table entries (id bigint primary key, date date)");
        }
        var repo = SQLRepositoryProxyFactory.<LegacyRepository>standalone(source).createProxy(LegacyRepository.class);
        var row = new Legacy(1, LocalDate.of(2026, 12, 30));
        repo.save(row);
        assertEquals(row, repo.findById(1L).orElseThrow());
    }

    @Entity("line_items")
    record Line(long from, long to, String value) {}

    @Repository
    interface Lines {
        @Save Line save(Line row);
        @Delete boolean delete(Line row);
        @Select("select * from line_items order by \"to\"")
        List<Line> all();
    }

    @Test
    void bothQuotedKeyColumnsRestrictUpdatesAndDeletes() {
        source.setURL("jdbc:h2:mem:quoted_composite;DB_CLOSE_DELAY=-1");
        var ddl = new DDL(source);
        var table = ddl.createTable("line_items");
        table.addColumn("from").bigint();
        table.addColumn("to").bigint();
        table.addColumn("value").varchar(20);
        table.setPrimaryKey(table.getColumn("from"), table.getColumn("to"));
        ddl.execute();

        var repo = SQLRepositoryProxyFactory.<Lines>standalone(source).createProxy(Lines.class);
        repo.save(new Line(1, 2, "first"));
        var other = repo.save(new Line(1, 3, "second"));
        var changed = repo.save(new Line(1, 2, "changed"));
        assertEquals(List.of(changed, other), repo.all());
        assertTrue(repo.delete(changed));
        assertEquals(List.of(other), repo.all());
    }

    @Entity("parents")
    record Parent(long id, String label, List<Child> children) {}

    @Entity("group")
    record Child(long key, String value) {}

    @Repository
    interface Parents extends CrudRepository<Parent, Long> {}

    @Test
    void collectionSaveAndBothDeletePathsQuoteForeignKeys() throws SQLException {
        source.setURL("jdbc:h2:mem:quoted_relations;DB_CLOSE_DELAY=-1");
        var ddl = new DDL(source);
        var parents = ddl.createTable("parents");
        parents.addColumn("id").bigint().primaryKey();
        parents.addColumn("label").varchar(20);
        var children = ddl.createTable("group");
        children.addColumn("key").bigint().primaryKey();
        children.addColumn("value").varchar(20);
        children.addColumn("from").bigint().foreignKey("parents", "id");
        ddl.execute();

        var repo = SQLRepositoryProxyFactory.<Parents>standalone(source).createProxy(Parents.class);
        var parent = new Parent(1, "parent", List.of(new Child(2, "first")));
        repo.save(parent);
        repo.save(new Parent(1, "parent", List.of(new Child(2, "changed"))));
        try (var connection = source.getConnection(); var statement = connection.createStatement();
             var rows = statement.executeQuery("select \"value\" from \"group\" where \"from\" = 1")) {
            assertTrue(rows.next());
            assertEquals("changed", rows.getString(1));
        }
        assertTrue(repo.delete(parent));
        repo.save(parent);
        assertTrue(repo.deleteById(1L));
    }
}
