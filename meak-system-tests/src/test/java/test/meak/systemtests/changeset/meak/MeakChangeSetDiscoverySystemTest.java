package test.meak.systemtests.changeset.meak;

import dev.meak.context.AppContext;
import dev.meak.context.Component;
import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;
import dev.meak.sql.DataSourceProvider;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

class MeakChangeSetDiscoverySystemTest {

    @Test
    void meakContextDiscoversAndRunsChangeSetsWithoutAdditionalComponentAnnotation() throws SQLException {
        var dataSource = dataSource("meak-changeset-discovery");
        var context = AppContext.builder()
                .withComponentAnnotation(Component.class)
                .withSingleton(dataSource)
                .withBasePackageClass(DataSourceProvider.class)
                .withPackage(ChangeSet.class.getPackageName())
                .withPackage(getClass().getPackageName())
                .build();

        assertThat(context.getSingleton(MeakDiscoveredChangeSet.class)).isNotNull();
        assertThat(count(dataSource, "select count(*) from meak_discovered_change")).isEqualTo(1);
    }

    private JdbcDataSource dataSource(String name) {
        var dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1");
        return dataSource;
    }

    private int count(JdbcDataSource dataSource, String sql) throws SQLException {
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var resultSet = statement.executeQuery(sql)) {
            assertThat(resultSet.next()).isTrue();
            return resultSet.getInt(1);
        }
    }
}

@ChangeSet("meak-discovered")
class MeakDiscoveredChangeSet {

    @Change("001-create")
    void create(DDL ddl) {
        var table = ddl.createTableIfNotExists("meak_discovered_change");
        table.addColumn("id").bigint().primaryKey();
    }

    @Change("002-insert")
    void insert(DDL ddl) {
        ddl.sql("insert into meak_discovered_change (id) values (1)");
    }
}
