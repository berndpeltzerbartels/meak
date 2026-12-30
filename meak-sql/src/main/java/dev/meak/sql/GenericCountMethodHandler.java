package dev.meak.sql;

import lombok.RequiredArgsConstructor;

import javax.sql.DataSource;
import java.lang.reflect.Method;
import java.sql.SQLException;

@RequiredArgsConstructor
class GenericCountMethodHandler implements SQLMethodHandler {
    private final DataSource dataSource;
    private final Class<?> entityType;
    private EntitySQLMapping mapping;
    private String sql;

    @Override
    public boolean matches(Method method) {
        return false;
    }

    @Override
    public void init(Method method) {
        this.mapping = new EntitySQLMapping(entityType);
        this.sql = "select count(*) from " + mapping.resolveTable(dataSource);
    }

    @Override
    public Object invoke(Object[] args) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(sql);
             var resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getLong(1);
        } catch (SQLException e) {
            throw new RuntimeException("Could not execute count for " + mapping.tableName(), e);
        }
    }
}
