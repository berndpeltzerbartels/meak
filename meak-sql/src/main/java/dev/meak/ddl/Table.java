package dev.meak.ddl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class Table {
    private final String name;
    private final Map<String, Column> columns = new LinkedHashMap<>();
    private final boolean createIfNotExists;
    private final List<Index> indexes = new ArrayList<>();
    private final List<List<Column>> uniqueConstraints = new ArrayList<>();
    private final List<ForeignKey> foreignKeys = new ArrayList<>();
    private PrimaryKey primaryKey;

    Table(String name, boolean createIfNotExists) {
        this.name = DDL.validateIdentifier(name, "table name");
        this.createIfNotExists = createIfNotExists;
    }

    public String name() {
        return name;
    }

    public Column addColumn(String name) {
        var column = new Column(this, name);
        if (columns.putIfAbsent(column.name(), column) != null) {
            throw new IllegalArgumentException("Duplicate column " + this.name + "." + column.name());
        }
        return column;
    }

    public Column getColumn(String name) {
        String validatedName = DDL.validateIdentifier(name, "column name");
        Column column = columns.get(validatedName);
        if (column == null) {
            throw new IllegalArgumentException("Table " + this.name + " has no column " + validatedName);
        }
        return column;
    }

    public PrimaryKey setPrimaryKey(Column... pkColumns) {
        if (primaryKey != null) {
            throw new IllegalStateException("Table " + name + " already has a primary key");
        }
        List<Column> validatedColumns = validateColumns("primary key", pkColumns);
        primaryKey = new PrimaryKey(this, validatedColumns);
        return primaryKey;
    }

    public void addIndex(String indexName, Column... columns) {
        indexes.add(new Index(DDL.validateIdentifier(indexName, "index name"), validateColumns("index", columns), false));
    }

    public void addIndexIfNotExists(String indexName, Column... columns) {
        indexes.add(new Index(DDL.validateIdentifier(indexName, "index name"), validateColumns("index", columns), true));
    }

    public void addUniqueConstraint(Column... columns) {
        uniqueConstraints.add(validateColumns("unique constraint", columns));
    }

    public void addForeignKey(PrimaryKey referencedKey, Column... localColumns) {
        Objects.requireNonNull(referencedKey, "referencedKey must not be null");
        if (referencedKey.table() == this) {
            throw new IllegalArgumentException("Foreign key on " + name + " must not reference the same table");
        }
        List<Column> validatedLocalColumns = validateColumns("foreign key", localColumns);
        List<Column> referencedColumns = referencedKey.columns();
        if (validatedLocalColumns.size() != referencedColumns.size()) {
            throw new IllegalArgumentException("Foreign key column count must match referenced primary key column count");
        }
        for (int i = 0; i < validatedLocalColumns.size(); i++) {
            Column localColumn = validatedLocalColumns.get(i);
            Column referencedColumn = referencedColumns.get(i);
            if (!localColumn.typeCompatibleWith(referencedColumn)) {
                throw new IllegalArgumentException("Foreign key column " + name + "." + localColumn.name()
                        + " is not compatible with " + referencedKey.table().name() + "." + referencedColumn.name());
            }
        }
        foreignKeys.add(new ForeignKey(referencedKey.table().name(),
                referencedColumns.stream().map(Column::name).toList(), validatedLocalColumns));
    }

    void addForeignKey(String referencedTable, String referencedColumn, Column localColumn) {
        DDL.validateIdentifier(referencedTable, "referenced table name");
        DDL.validateIdentifier(referencedColumn, "referenced column name");
        if (name.equalsIgnoreCase(referencedTable)) {
            throw new IllegalArgumentException("Foreign key on " + name + " must not reference the same table");
        }
        foreignKeys.add(new ForeignKey(referencedTable, List.of(referencedColumn),
                validateColumns("foreign key", localColumn)));
    }

    PrimaryKey primaryKeyForSingleReferencedColumn(Column referencedColumn) {
        Objects.requireNonNull(referencedColumn, "referencedColumn must not be null");
        if (referencedColumn.table() != this) {
            throw new IllegalArgumentException("Column " + referencedColumn.name() + " does not belong to table " + name);
        }
        if (primaryKey == null) {
            throw new IllegalArgumentException("Table " + name + " has no primary key");
        }
        if (primaryKey.columns().size() != 1 || primaryKey.columns().get(0) != referencedColumn) {
            throw new IllegalArgumentException("Column " + name + "." + referencedColumn.name()
                    + " is not the single-column primary key of table " + name);
        }
        return primaryKey;
    }

    List<String> statements(SqlDialect dialect) {
        validate();
        List<String> statements = new ArrayList<>();
        statements.add(createTableStatement(dialect));
        for (Index index : indexes) {
            String sql = createIndexStatement(dialect, index);
            if (dialect == SqlDialect.MYSQL && index.ifNotExists()) {
                statements.addAll(DDL.mysqlIndexGuard(name, index.name(), true, sql));
            } else {
                statements.add(sql);
            }
        }
        return statements;
    }

    private void validate() {
        if (columns.isEmpty()) {
            throw new IllegalStateException("Table " + name + " has no columns");
        }
        columns.values().forEach(Column::validate);
    }

    private String createTableStatement(SqlDialect dialect) {
        List<String> parts = columns.values().stream()
                .map(column -> column.definition(dialect, isPrimaryKeyColumn(column)))
                .collect(Collectors.toCollection(ArrayList::new));
        if (primaryKey != null) {
            parts.add("constraint " + DDL.sqlIdentifier(dialect, constraintName("pk", primaryKey.columns()))
                    + " primary key (" + columnNames(dialect, primaryKey.columns()) + ")");
        }
        for (List<Column> uniqueConstraint : uniqueConstraints) {
            parts.add("constraint " + DDL.sqlIdentifier(dialect, constraintName("uq", uniqueConstraint))
                    + " unique (" + columnNames(dialect, uniqueConstraint) + ")");
        }
        for (ForeignKey foreignKey : foreignKeys) {
            parts.add("constraint " + DDL.sqlIdentifier(dialect, constraintName("fk_" + foreignKey.referencedTable(), foreignKey.localColumns()))
                    + " foreign key (" + columnNames(dialect, foreignKey.localColumns()) + ") references "
                    + DDL.sqlIdentifier(dialect, foreignKey.referencedTable()) + " ("
                    + foreignKey.referencedColumns().stream().map(column -> DDL.sqlIdentifier(dialect, column))
                            .collect(Collectors.joining(", ")) + ")");
        }
        if (createIfNotExists && dialect == SqlDialect.SQL_SERVER) {
            return "if object_id(N'" + name + "', N'U') is null create table "
                    + DDL.sqlIdentifier(dialect, name) + " (" + String.join(", ", parts) + ")";
        }
        return "create table " + (createIfNotExists ? "if not exists " : "")
                + DDL.sqlIdentifier(dialect, name) + " (" + String.join(", ", parts) + ")";
    }

    private String createIndexStatement(SqlDialect dialect, Index index) {
        boolean guard = index.ifNotExists() && dialect == SqlDialect.SQL_SERVER;
        String prefix = guard ? "if not exists (select 1 from sys.indexes where object_id = object_id(N'"
                + name + "') and name = N'" + index.name() + "') " : "";
        return prefix + "create index " + (index.ifNotExists() && !guard && dialect != SqlDialect.MYSQL ? "if not exists " : "")
                + DDL.sqlIdentifier(dialect, index.name())
                + " on " + DDL.sqlIdentifier(dialect, name) + " (" + columnNames(dialect, index.columns()) + ")";
    }

    private List<Column> validateColumns(String purpose, Column... columns) {
        if (columns == null || columns.length == 0) {
            throw new IllegalArgumentException("At least one column is required for " + purpose);
        }
        List<Column> result = Arrays.asList(columns);
        for (Column column : result) {
            if (column == null) {
                throw new IllegalArgumentException("Column for " + purpose + " must not be null");
            }
            if (column.table() != this) {
                throw new IllegalArgumentException("Column " + column.name() + " does not belong to table " + name);
            }
            if (!this.columns.containsValue(column)) {
                throw new IllegalArgumentException("Column " + column.name() + " is not registered in table " + name);
            }
            column.validate();
        }
        if (result.stream().map(Column::name).distinct().count() != result.size()) {
            throw new IllegalArgumentException("Duplicate columns are not allowed for " + purpose);
        }
        return List.copyOf(result);
    }

    private boolean isPrimaryKeyColumn(Column column) {
        return primaryKey != null && primaryKey.columns().contains(column);
    }

    private static String columnNames(SqlDialect dialect, List<Column> columns) {
        return columns.stream()
                .map(column -> DDL.sqlIdentifier(dialect, column.name()))
                .collect(Collectors.joining(", "));
    }

    static String constraintName(String tableName, String prefix, String... columnNames) {
        if (columnNames == null || columnNames.length == 0) {
            throw new IllegalArgumentException("At least one column is required");
        }
        return prefix + "_" + DDL.validateIdentifier(tableName, "table name") + "_"
                + Arrays.stream(columnNames)
                .map(columnName -> DDL.validateIdentifier(columnName, "column name"))
                .collect(Collectors.joining("_"));
    }

    static String constraintName(String tableName, String prefix, List<String> columnNames) {
        return constraintName(tableName, prefix, columnNames.toArray(String[]::new));
    }

    private String constraintName(String prefix, List<Column> columns) {
        return constraintName(name, prefix, columns.stream().map(Column::name).toList());
    }

    private record ForeignKey(String referencedTable, List<String> referencedColumns, List<Column> localColumns) {
    }

    private record Index(String name, List<Column> columns, boolean ifNotExists) {
    }
}
