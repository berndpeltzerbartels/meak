package dev.meak.sql;

import java.math.BigInteger;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

class GeneratedPrimaryKey {

    boolean isAutoIncrement(Connection connection, EntitySQLMapping mapping,
                            EntitySQLMapping.Property primaryKey) throws SQLException {
        if (!primaryKey.writable() && !mapping.type().isRecord()) {
            return false;
        }
        try (ResultSet columns = connection.getMetaData().getColumns(null, null,
                mapping.physicalTable(), mapping.physicalColumn(primaryKey))) {
            if (columns.next()) {
                return "YES".equalsIgnoreCase(columns.getString("IS_AUTOINCREMENT"));
            }
        }
        try (ResultSet columns = connection.getMetaData().getColumns(null, null,
                mapping.physicalTable().toUpperCase(Locale.ROOT), mapping.physicalColumn(primaryKey).toUpperCase(Locale.ROOT))) {
            return columns.next() && "YES".equalsIgnoreCase(columns.getString("IS_AUTOINCREMENT"));
        }
    }

    boolean isUnset(EntitySQLMapping.Property primaryKey, Object entity) {
        Object value = primaryKey.get(entity);
        if (value == null) {
            return true;
        }
        if (value instanceof Number number) {
            return number.doubleValue() == 0d;
        }
        return false;
    }

    List<EntitySQLMapping.Property> unsetGeneratedKeys(List<EntitySQLMapping.Property> generatedKeys, Object entity) {
        var unset = new ArrayList<EntitySQLMapping.Property>();
        for (EntitySQLMapping.Property generatedKey : generatedKeys) {
            if (isUnset(generatedKey, entity)) {
                unset.add(generatedKey);
            }
        }
        return List.copyOf(unset);
    }

    String[] columnNames(EntitySQLMapping mapping, List<EntitySQLMapping.Property> generatedKeys) {
        return generatedKeys.stream()
                .map(mapping::physicalColumn)
                .toArray(String[]::new);
    }

    Object applyGeneratedKeys(ResultSet generatedKeys, List<EntitySQLMapping.Property> primaryKeys,
                              Object entity) throws SQLException {
        if (!generatedKeys.next()) {
            throw new SQLException("No generated key returned for " + entity.getClass().getName());
        }
        var values = new java.util.HashMap<String, Object>();
        for (int i = 0; i < primaryKeys.size(); i++) {
            var key = primaryKeys.get(i);
            Object value = toPropertyValue(generatedKeys.getObject(i + 1), key.type());
            if (entity.getClass().isRecord()) {
                values.put(key.name(), value);
            } else {
                key.set(entity, value);
            }
        }
        if (values.isEmpty()) return entity;
        // Recreate the full record, including unmapped components, in declaration order.
        var components = entity.getClass().getRecordComponents();
        Class<?>[] types = new Class<?>[components.length];
        Object[] args = new Object[components.length];
        try {
            for (int i = 0; i < components.length; i++) {
                var component = components[i];
                types[i] = component.getType();
                var accessor = component.getAccessor();
                accessor.setAccessible(true);
                args[i] = values.containsKey(component.getName())
                        ? values.get(component.getName()) : accessor.invoke(entity);
            }
            var constructor = entity.getClass().getDeclaredConstructor(types);
            constructor.setAccessible(true);
            return constructor.newInstance(args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot construct " + entity.getClass().getName() + " with generated keys", e);
        }
    }

    private Object toPropertyValue(Object value, Class<?> targetType) {
        if (value == null || targetType.isInstance(value)) {
            return value;
        }
        if (targetType == Long.TYPE || targetType == Long.class) {
            return ((Number) value).longValue();
        }
        if (targetType == Integer.TYPE || targetType == Integer.class) {
            return ((Number) value).intValue();
        }
        if (targetType == Short.TYPE || targetType == Short.class) {
            return ((Number) value).shortValue();
        }
        if (targetType == Byte.TYPE || targetType == Byte.class) {
            return ((Number) value).byteValue();
        }
        if (targetType == BigInteger.class) {
            return BigInteger.valueOf(((Number) value).longValue());
        }
        if (targetType == String.class) {
            return value.toString();
        }
        return value;
    }
}
