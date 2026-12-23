package dev.meak.ddl;

import java.sql.SQLException;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import javax.sql.DataSource;

public class DDL {
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Set<String> RESERVED_WORDS = Set.of(
            "constraint", "foreign", "group", "index", "key", "order", "primary", "select", "table", "user");

    private final DataSource dataSource;
    private final List<Operation> operations = new ArrayList<>();
    private final Set<String> tableNames = new LinkedHashSet<>();

    public DDL(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    DDL() {
        this.dataSource = null;
    }

    public Table createTable(String name) {
        return createTable(name, false);
    }

    public Table createTableIfNotExists(String name) {
        return createTable(name, true);
    }

    public AlterTable alterTable(String name) {
        return new AlterTable(this, name);
    }

    public DDL renameTable(String tableName, String newTableName) {
        operations.add(new RenameTableOperation(
                validateIdentifier(tableName, "table name"),
                validateIdentifier(newTableName, "new table name")));
        return this;
    }

    public DDL dropTable(String tableName) {
        operations.add(new DropTableOperation(validateIdentifier(tableName, "table name"), false));
        return this;
    }

    private Table createTable(String name, boolean ifNotExists) {
        var table = new Table(name, ifNotExists);
        if (!tableNames.add(table.name())) {
            throw new IllegalArgumentException("Duplicate table " + table.name());
        }
        operations.add(new TableOperation(table));
        return table;
    }

    public DDL dropTableIfExists(String tableName) {
        operations.add(new DropTableOperation(validateIdentifier(tableName, "table name"), true));
        return this;
    }

    public DDL sql(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("sql must not be blank");
        }
        operations.add(new SqlOperation(sql.strip()));
        return this;
    }

    public DDL trigger(String sql) {
        return sql(sql);
    }

    public List<String> statements(SqlDialect dialect) {
        List<String> statements = new ArrayList<>();
        for (Operation operation : operations) {
            statements.addAll(operation.statements(dialect));
        }
        return List.copyOf(statements);
    }

    public void execute() {
        if (dataSource == null) {
            throw new IllegalStateException("DDL execution requires a DataSource");
        }
        try (var connection = dataSource.getConnection()) {
            execute(connection, SqlDialect.detect(connection));
        } catch (SQLException e) {
            throw new IllegalStateException("DDL execution failed", e);
        }
    }

    void execute(Connection connection, SqlDialect dialect) {
        List<String> statements = statements(dialect);
        try (var statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("DDL execution failed", e);
        }
    }

    static String validateIdentifier(String identifier, String label) {
        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        if (!IDENTIFIER.matcher(identifier).matches()) {
            throw new IllegalArgumentException(label + " must be a portable SQL identifier: " + identifier);
        }
        return identifier;
    }

    static String sqlIdentifier(SqlDialect dialect, String identifier) {
        if (!isReservedWord(identifier) && !(dialect == SqlDialect.ORACLE && identifier.startsWith("_"))) {
            return identifier;
        }
        return switch (dialect) {
            case SQL_SERVER -> "[" + identifier + "]";
            case H2, POSTGRESQL, ORACLE -> "\"" + identifier + "\"";
            case MYSQL, MARIADB -> "`" + identifier + "`";
        };
    }

    // MySQL lacks conditional index DDL. Keep offline scripts and JDBC execution identical.
    // Only validated identifiers and generated index DDL enter these statements.
    static List<String> mysqlIndexGuard(String table, String index, boolean create, String sql) {
        String exists = "exists (select 1 from information_schema.statistics where table_schema = database()"
                + " and table_name = '" + table + "' and index_name = '" + index + "')";
        return List.of("set @meak_index_sql = if(" + (create ? "not " : "") + exists + ", '" + sql + "', 'do 0')",
                "prepare meak_index_stmt from @meak_index_sql",
                "execute meak_index_stmt",
                "deallocate prepare meak_index_stmt",
                "set @meak_index_sql = null");
    }

    private static boolean isReservedWord(String identifier) {
        return RESERVED_WORDS.contains(identifier.toLowerCase(Locale.ROOT));
    }

    void addOperation(Operation operation) {
        operations.add(operation);
    }

    interface Operation {
        List<String> statements(SqlDialect dialect);
    }

    private record TableOperation(Table table) implements Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            return table.statements(dialect);
        }
    }

    private record RenameTableOperation(String tableName, String newTableName) implements Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            if (dialect == SqlDialect.SQL_SERVER) {
                return List.of("exec sp_rename '" + tableName + "', '" + newTableName + "'");
            }
            return List.of("alter table " + sqlIdentifier(dialect, tableName)
                    + " rename to " + sqlIdentifier(dialect, newTableName));
        }
    }

    private record DropTableOperation(String tableName, boolean ifExists) implements Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            return List.of("drop table " + (ifExists ? "if exists " : "") + sqlIdentifier(dialect, tableName));
        }
    }

    private record SqlOperation(String sql) implements Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            return List.of(sql);
        }
    }
}
