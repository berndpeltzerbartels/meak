package dev.meak.ddl;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Locale;

public enum SqlDialect {
    H2,
    MARIADB,
    POSTGRESQL,
    ORACLE,
    SQL_SERVER;

    static SqlDialect detect(Connection connection) {
        try {
            String productName = connection.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT);
            if (productName.contains("oracle")) return ORACLE;
            if (productName.contains("microsoft sql server")) return SQL_SERVER;
            if (productName.contains("h2")) {
                return H2;
            }
            if (productName.contains("mariadb") || productName.contains("mysql")) {
                return MARIADB;
            }
            if (productName.contains("postgres")) {
                return POSTGRESQL;
            }
            throw new IllegalArgumentException("Unsupported database product: " + productName);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not detect SQL dialect", e);
        }
    }
}
