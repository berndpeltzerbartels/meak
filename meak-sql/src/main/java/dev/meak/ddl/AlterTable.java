package dev.meak.ddl;

import java.util.List;

public class AlterTable {
    private final DDL ddl;
    private final String tableName;

    AlterTable(DDL ddl, String tableName) {
        this.ddl = ddl;
        this.tableName = DDL.validateIdentifier(tableName, "table name");
    }

    public String name() {
        return tableName;
    }

    public AlterTable renameTo(String newTableName) {
        ddl.renameTable(tableName, newTableName);
        return this;
    }

    public ColumnAddition addColumn(String columnName) {
        return new ColumnAddition(this, columnName);
    }

    public AlterTable addColumn(String columnName, ColumnType columnType) {
        return addColumn(new Column(new Table(tableName, false), columnName).type(columnType));
    }

    AlterTable addColumn(Column column) {
        ddl.addOperation(new AddColumnOperation(tableName, column));
        return this;
    }

    public AlterTable renameColumn(String columnName, String newColumnName) {
        ddl.addOperation(new RenameColumnOperation(tableName,
                DDL.validateIdentifier(columnName, "column name"),
                DDL.validateIdentifier(newColumnName, "new column name")));
        return this;
    }

    public ColumnChange alterColumn(String columnName) {
        return new ColumnChange(this, columnName);
    }

    public AlterTable dropColumn(String columnName) {
        ddl.addOperation(new DropColumnOperation(tableName, DDL.validateIdentifier(columnName, "column name")));
        return this;
    }

    public AlterTable dropPrimaryKey(String... columnNames) {
        ddl.addOperation(new DropPrimaryKeyOperation(tableName, Table.constraintName(tableName, "pk", columnNames)));
        return this;
    }

    public AlterTable dropUniqueConstraint(String... columnNames) {
        ddl.addOperation(new DropUniqueConstraintOperation(tableName, Table.constraintName(tableName, "uq", columnNames)));
        return this;
    }

    public AlterTable dropForeignKey(String referencedTableName, String... localColumnNames) {
        String referenced = DDL.validateIdentifier(referencedTableName, "referenced table name");
        ddl.addOperation(new DropForeignKeyOperation(tableName,
                Table.constraintName(tableName, "fk_" + referenced, localColumnNames)));
        return this;
    }

    /** Enforce uniqueness of the key columns only for rows where nullColumn is null.
     * Use non-null key columns for consistent behavior across databases. */
    public AlterTable addUniqueIndexWhereNull(String indexName, String nullColumn, String... columns) {
        ddl.addOperation(new ConditionalUniqueIndex(tableName, indexName, nullColumn, columns));
        return this;
    }

    public AlterTable dropIndex(String indexName) {
        return dropIndex(indexName, false);
    }

    public AlterTable dropIndexIfExists(String indexName) {
        return dropIndex(indexName, true);
    }

    private AlterTable dropIndex(String indexName, boolean ifExists) {
        ddl.addOperation(new DropIndexOperation(tableName, DDL.validateIdentifier(indexName, "index name"), ifExists));
        return this;
    }

    public static class ColumnAddition {
        private final AlterTable table;
        private final Column column;

        private ColumnAddition(AlterTable table, String columnName) {
            this.table = table;
            this.column = new Column(new Table(table.tableName, false), columnName);
        }

        public AlterTable type(ColumnType columnType) {
            column.type(columnType);
            return apply();
        }

        public AlterTable bigint() {
            column.bigint();
            return apply();
        }

        public AlterTable integer() {
            column.integer();
            return apply();
        }

        public AlterTable varchar(int length) {
            column.varchar(length);
            return apply();
        }

        public AlterTable text() {
            column.text();
            return apply();
        }

        public AlterTable bool() {
            column.bool();
            return apply();
        }

        public AlterTable date() {
            column.date();
            return apply();
        }

        public AlterTable time() {
            column.time();
            return apply();
        }

        public AlterTable timestamp() {
            column.timestamp();
            return apply();
        }

        public AlterTable decimal() {
            column.decimal();
            return apply();
        }

        public AlterTable decimal(int precision, int scale) {
            column.decimal(precision, scale);
            return apply();
        }

        public ColumnAddition notNull() {
            column.notNull();
            return this;
        }

        public ColumnAddition nullable() {
            column.nullable();
            return this;
        }

        private AlterTable apply() {
            table.addColumn(column);
            return table;
        }
    }

    public static class ColumnChange {
        private final AlterTable table;
        private final Column column;

        private Nullability nullability = Nullability.UNSPECIFIED;

        /** Allow nulls after the type change. Finish with a type method such as varchar(20). */
        public ColumnChange nullable() {
            nullability = Nullability.NULLABLE;
            return this;
        }

        /** Require a value after the type change. Backfill existing nulls first. */
        public ColumnChange notNull() {
            nullability = Nullability.NOT_NULL;
            return this;
        }

        private ColumnChange(AlterTable table, String columnName) {
            this.table = table;
            this.column = new Column(new Table(table.tableName, false), columnName);
        }

        public AlterTable type(ColumnType columnType) {
            column.type(columnType);
            return apply();
        }

        public AlterTable bigint() {
            column.bigint();
            return apply();
        }

        public AlterTable integer() {
            column.integer();
            return apply();
        }

        public AlterTable varchar(int length) {
            column.varchar(length);
            return apply();
        }

        public AlterTable text() {
            column.text();
            return apply();
        }

        public AlterTable bool() {
            column.bool();
            return apply();
        }

        public AlterTable date() {
            column.date();
            return apply();
        }

        public AlterTable time() {
            column.time();
            return apply();
        }

        public AlterTable timestamp() {
            column.timestamp();
            return apply();
        }

        public AlterTable decimal() {
            column.decimal();
            return apply();
        }

        public AlterTable decimal(int precision, int scale) {
            column.decimal(precision, scale);
            return apply();
        }

        private AlterTable apply() {
            table.ddl.addOperation(new AlterColumnTypeOperation(table.tableName, column, nullability));
            return table;
        }
    }

    private record AddColumnOperation(String tableName, Column column) implements DDL.Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            return List.of("alter table " + DDL.sqlIdentifier(dialect, tableName)
                    + (dialect == SqlDialect.ORACLE || dialect == SqlDialect.SQL_SERVER ? " add " : " add column ") + column.definition(dialect, false));
        }
    }

    private record RenameColumnOperation(String tableName, String columnName, String newColumnName) implements DDL.Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            if (dialect == SqlDialect.SQL_SERVER) {
                return List.of("exec sp_rename '" + tableName + "." + columnName + "', '" + newColumnName + "', 'COLUMN'");
            }
            return List.of("alter table " + DDL.sqlIdentifier(dialect, tableName)
                    + " rename column " + DDL.sqlIdentifier(dialect, columnName)
                    + " to " + DDL.sqlIdentifier(dialect, newColumnName));
        }
    }

    private enum Nullability { UNSPECIFIED, NULLABLE, NOT_NULL }

    private record AlterColumnTypeOperation(String tableName, Column column, Nullability nullability) implements DDL.Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            column.validate();
            String table = DDL.sqlIdentifier(dialect, tableName);
            String name = DDL.sqlIdentifier(dialect, column.name());
            String alter = "alter table " + table;
            String type = column.typeSql(dialect);
            String suffix = switch (nullability) {
                case UNSPECIFIED -> "";
                case NULLABLE -> " null";
                case NOT_NULL -> " not null";
            };
            return switch (dialect) {
                case MYSQL, MARIADB -> List.of(alter + " modify column " + name + " " + type + suffix);
                case SQL_SERVER -> List.of(alter + " alter column " + name + " " + type + suffix);
                case H2, POSTGRESQL -> {
                    String prefix = alter + " alter column " + name;
                    String change = prefix + " type " + type;
                    if (suffix.isEmpty()) yield List.of(change);
                    String allow = dialect == SqlDialect.H2 ? " set null" : " drop not null";
                    yield List.of(change, prefix + (nullability == Nullability.NULLABLE ? allow : " set not null"));
                }
                case ORACLE -> {
                    String modify = alter + " modify (" + name + " " + type;
                    if (suffix.isEmpty()) yield List.of(modify + ")");
                    // Oracle rejects redundant NULL / NOT NULL clauses. Still apply the requested type.
                    String target = nullability == Nullability.NULLABLE ? "Y" : "N";
                    yield List.of("declare state char(1); begin select nullable into state from all_tab_columns"
                            + " where owner = sys_context('USERENV','CURRENT_SCHEMA') and table_name = '"
                            + oracleName(table) + "' and column_name = '" + oracleName(name) + "';"
                            + " if state = '" + target + "' then execute immediate '" + modify + ")';"
                            + " else execute immediate '" + modify + suffix + ")'; end if; end;");
                }
            };
        }

        private static String oracleName(String identifier) {
            return identifier.startsWith("\"") ? identifier.substring(1, identifier.length() - 1)
                    : identifier.toUpperCase(java.util.Locale.ROOT);
        }
    }

    private record DropColumnOperation(String tableName, String columnName) implements DDL.Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            return List.of("alter table " + DDL.sqlIdentifier(dialect, tableName)
                    + " drop column " + DDL.sqlIdentifier(dialect, columnName));
        }
    }

    private record DropUniqueConstraintOperation(String tableName, String constraintName) implements DDL.Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            return switch (dialect) {
                case H2, POSTGRESQL, ORACLE, SQL_SERVER -> List.of("alter table " + DDL.sqlIdentifier(dialect, tableName)
                        + " drop constraint " + DDL.sqlIdentifier(dialect, constraintName));
                case MYSQL, MARIADB -> List.of("drop index " + DDL.sqlIdentifier(dialect, constraintName)
                        + " on " + DDL.sqlIdentifier(dialect, tableName));
            };
        }
    }

    private record DropForeignKeyOperation(String tableName, String constraintName) implements DDL.Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            return switch (dialect) {
                case H2, POSTGRESQL, ORACLE, SQL_SERVER -> List.of("alter table " + DDL.sqlIdentifier(dialect, tableName)
                        + " drop constraint " + DDL.sqlIdentifier(dialect, constraintName));
                case MYSQL, MARIADB -> List.of("alter table " + DDL.sqlIdentifier(dialect, tableName)
                        + " drop foreign key " + DDL.sqlIdentifier(dialect, constraintName));
            };
        }
    }

    private record DropPrimaryKeyOperation(String tableName, String constraintName) implements DDL.Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            return List.of("alter table " + DDL.sqlIdentifier(dialect, tableName) + switch (dialect) {
                case H2, POSTGRESQL, ORACLE, SQL_SERVER -> " drop constraint " + DDL.sqlIdentifier(dialect, constraintName);
                case MYSQL, MARIADB -> " drop primary key";
            });
        }
    }

    private record DropIndexOperation(String tableName, String indexName, boolean ifExists) implements DDL.Operation {
        @Override
        public List<String> statements(SqlDialect dialect) {
            return switch (dialect) {
                case SQL_SERVER -> List.of("drop index " + (ifExists ? "if exists " : "")
                        + DDL.sqlIdentifier(dialect, indexName) + " on " + DDL.sqlIdentifier(dialect, tableName));
                case H2, MARIADB -> ConditionalUniqueIndex.drop(dialect, tableName, indexName, ifExists);
                case POSTGRESQL, ORACLE -> List.of("drop index " + (ifExists ? "if exists " : "")
                        + DDL.sqlIdentifier(dialect, indexName));
                case MYSQL -> {
                    String sql = "drop index " + DDL.sqlIdentifier(dialect, indexName)
                            + " on " + DDL.sqlIdentifier(dialect, tableName);
                    yield ifExists ? DDL.mysqlIndexGuard(tableName, indexName, false, sql) : List.of(sql);
                }
            };
        }
    }
}
