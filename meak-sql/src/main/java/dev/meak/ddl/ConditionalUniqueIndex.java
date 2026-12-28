package dev.meak.ddl;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

record ConditionalUniqueIndex(String table, String index, String nullColumn, List<String> columns) implements DDL.Operation {
    ConditionalUniqueIndex(String table, String index, String nullColumn, String[] columns) {
        this(table, DDL.validateIdentifier(index, "index name"), DDL.validateIdentifier(nullColumn, "null column"),
                validatedKeys(columns));
    }

    private static List<String> validatedKeys(String[] keys) {
        if (keys == null || keys.length == 0) throw new IllegalArgumentException("Index requires at least one key column");
        return Arrays.stream(keys).map(key -> DDL.validateIdentifier(key, "index column")).toList();
    }

    @Override
    public List<String> statements(SqlDialect dialect) {
        String tableSql = DDL.sqlIdentifier(dialect, table);
        String indexSql = DDL.sqlIdentifier(dialect, index);
        String predicate = DDL.sqlIdentifier(dialect, nullColumn) + " is null";
        var keys = columns.stream().map(key -> DDL.sqlIdentifier(dialect, key)).toList();
        String keyList = String.join(", ", keys);
        String create = "create unique index " + indexSql + " on " + tableSql + " (";
        // A NULL discriminator allows repeated historical keys on engines with distinct NULLs.
        String discriminator = "case when " + predicate + " then 1 end";
        String helper = helper(index);
        String comment = " comment 'meak:" + helper + "'";
        return switch (dialect) {
            case POSTGRESQL, SQL_SERVER -> List.of(create + keyList + ") where " + predicate);
            case ORACLE -> List.of(create + keys.stream().map(key -> "case when " + predicate + " then " + key + " end")
                    .collect(Collectors.joining(", ")) + ")");
            case MYSQL -> List.of(create + keyList + ", (" + discriminator + "))");
            case MARIADB -> List.of("alter table " + tableSql + " add column " + helper
                    + " integer generated always as (" + discriminator + ") virtual invisible" + comment
                    + ", add unique index " + indexSql + " (" + keyList + ", " + helper + ")");
            case H2 -> List.of("alter table " + tableSql + " add column " + helper
                    + " integer invisible generated always as (" + discriminator + ")" + comment,
                    "create unique nulls distinct index " + indexSql + " on " + tableSql + " (" + keyList + ", " + helper + ")");
        };
    }

    // One stable, bounded identifier per index, independent of a later table rename.
    private static String helper(String index) {
        return "meak_uq_" + UUID.nameUUIDFromBytes(index.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8))
                .toString().replace("-", "");
    }

    static List<String> drop(SqlDialect dialect, String table, String index, boolean ifExists) {
        String tableSql = DDL.sqlIdentifier(dialect, table);
        String helper = helper(index);
        String drop = "drop index " + (ifExists ? "if exists " : "") + DDL.sqlIdentifier(dialect, index);
        String cleanup = "alter table " + tableSql + " drop column " + helper;
        // A drop can also target an ordinary index. Never remove an unmarked application column.
        if (dialect == SqlDialect.H2) {
            return List.of(drop, "execute immediate case when exists (select 1 from information_schema.columns"
                    + " where table_schema = current_schema and upper(table_name) = upper('" + table + "')"
                    + " and upper(column_name) = upper('" + helper + "') and is_generated = 'ALWAYS'"
                    + " and remarks = 'meak:" + helper + "') then '" + cleanup + "' else '' end");
        }
        return List.of(drop + " on " + tableSql, "begin not atomic if exists (select 1 from information_schema.columns"
                + " where table_schema = database() and table_name = '" + table + "' and column_name = '" + helper
                + "' and is_generated = 'ALWAYS' and column_comment = 'meak:" + helper + "') then "
                + cleanup + "; end if; end");
    }
}
