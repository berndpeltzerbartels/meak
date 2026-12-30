package dev.meak.sql.internal;

import dev.meak.ddl.SqlDialect;

import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Set;

/** Common spelling for portable names in migrations and generated repository SQL. */
public enum SqlIdentifiers {
    STANDARD("\"", "\""), MYSQL("`", "`"), SQL_SERVER("[", "]"), ORACLE("\"", "\"");

    private static final Set<String> RESERVED = Set.of(
            "check", "column", "constraint", "date", "day", "foreign", "from", "group", "index",
            "key", "limit", "month", "offset", "order", "primary", "references", "select", "table",
            "timestamp", "to", "unique", "user", "value", "values", "where", "year");

    private final String open;
    private final String close;

    SqlIdentifiers(String open, String close) {
        this.open = open;
        this.close = close;
    }

    public static SqlIdentifiers forDialect(SqlDialect dialect) {
        return switch (dialect) {
            case MYSQL, MARIADB -> MYSQL;
            case SQL_SERVER -> SQL_SERVER;
            case ORACLE -> ORACLE;
            case H2, POSTGRESQL -> STANDARD;
        };
    }

    public static SqlIdentifiers forDatabase(DatabaseMetaData metadata) throws SQLException {
        String product = metadata.getDatabaseProductName().toLowerCase(Locale.ROOT);
        if (product.contains("microsoft sql server")) return SQL_SERVER;
        if (product.contains("oracle")) return ORACLE;
        return "`".equals(metadata.getIdentifierQuoteString()) ? MYSQL : STANDARD;
    }

    public static boolean mayNeedQuotes(String name) {
        return ORACLE.needsQuotes(name);
    }

    public boolean needsQuotes(String name) {
        return RESERVED.contains(name.toLowerCase(Locale.ROOT)) || (this == ORACLE && name.startsWith("_"));
    }

    public String render(String name) {
        return needsQuotes(name) ? open + name.replace(close, close + close) + close : name;
    }
}
