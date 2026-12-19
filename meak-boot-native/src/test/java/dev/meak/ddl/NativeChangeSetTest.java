package dev.meak.ddl;

import dev.meak.boot.nativeimage.NativeAppContextBuilder;
import dev.meak.sql.DataSourceProvider;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NativeChangeSetTest {
    @ChangeSet("customers")
    static class Customers {
        @Change("001-create")
        public void createCustomers(DDL ddl) {
            ddl.createTable("customers").addColumn("id").bigint().primaryKey();
        }
    }

    @ChangeSet("orders")
    static class Orders {
        @Change("001-create")
        public void createOrders(DDL ddl) {
            ddl.createTable("orders").addColumn("id").bigint().primaryKey();
        }
    }

    @Test
    void discoversIndependentChangeSetsAndKeepsTheirHistoryOnRestart() throws Exception {
        var db = new JdbcDataSource();
        db.setURL("jdbc:h2:mem:native_change_sets");
        try (var connection = db.getConnection(); var sql = connection.createStatement()) {
            for (int startup = 0; startup < 2; startup++) {
                new NativeAppContextBuilder()
                        .withSingleton(new DataSourceProvider(db))
                        .withRegistry(() -> List.of(DDLChangeSetRunner.class, Orders.class, Customers.class))
                        .build();
                try (var rows = sql.executeQuery("""
                        select change_set_id from __meak_schema_change
                        where change_id='001-create' order by change_set_id
                        """)) {
                    assertTrue(rows.next());
                    assertEquals("customers", rows.getString(1));
                    assertTrue(rows.next());
                    assertEquals("orders", rows.getString(1));
                    assertFalse(rows.next());
                }
            }
        }
    }
}
