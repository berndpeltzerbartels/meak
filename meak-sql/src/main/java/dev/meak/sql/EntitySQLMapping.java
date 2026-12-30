package dev.meak.sql;

import dev.meak.sql.internal.SqlIdentifiers;
import dev.meak.utils.lang.FieldUtil;

import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

class EntitySQLMapping {

    private final Class<?> type;
    private final String tableName;
    private final List<Property> properties;

    private SqlIdentifiers identifiers;
    private String physicalTable;
    private Map<String, String> physicalColumns = Map.of();

    EntitySQLMapping(Class<?> type) {
        this.type = type;
        Entity entity = type.getAnnotation(Entity.class);
        if (entity == null) {
            throw new IllegalArgumentException("@Save parameter type must be annotated with @Entity: " + type.getName());
        }
        this.tableName = entity.value();
        this.properties = type.isRecord() ? recordProperties(type) : fieldProperties(type);
    }

    // JDBC expects unquoted names. Resolve their stored case before adding SQL delimiters:
    // an existing unquoted date can be DATE while a quoted "date" stays lowercase.
    void resolveIdentifiers(DatabaseMetaData metadata) throws SQLException {
        identifiers = SqlIdentifiers.forDatabase(metadata);
        if (!identifiers.needsQuotes(tableName) && properties.stream().noneMatch(p -> identifiers.needsQuotes(p.columnName()))) {
            return;
        }
        physicalColumns = new HashMap<>();
        readColumns(metadata, tableName);
        if (physicalTable == null && metadata.storesUpperCaseIdentifiers()) {
            readColumns(metadata, tableName.toUpperCase(Locale.ROOT));
        }
    }

    private void readColumns(DatabaseMetaData metadata, String table) throws SQLException {
        try (var columns = metadata.getColumns(null, null, table, null)) {
            while (columns.next()) {
                // In JDBC metadata patterns, an underscore also matches other characters.
                if (!table.equals(columns.getString("TABLE_NAME"))) continue;
                physicalTable = table;
                String name = columns.getString("COLUMN_NAME");
                physicalColumns.put(name.toLowerCase(Locale.ROOT), name);
            }
        }
    }

    String physicalTable() {
        return physicalTable == null ? tableName : physicalTable;
    }

    String physicalColumn(Property property) {
        String name = property.columnName();
        return physicalColumns.getOrDefault(name.toLowerCase(Locale.ROOT), name);
    }

    // count and findAll do not need column metadata or a second connection for ordinary table names.
    String resolveTable(DataSource source) {
        if (!SqlIdentifiers.mayNeedQuotes(tableName)) return tableName;
        try (var connection = source.getConnection()) {
            resolveIdentifiers(connection.getMetaData());
            return sqlTable();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not resolve table " + tableName, e);
        }
    }

    String sqlTable() {
        return identifiers.render(physicalTable());
    }

    String sqlColumn(Property property) {
        return identifiers.render(physicalColumn(property));
    }

    String sqlColumn(String column) {
        return identifiers.render(column);
    }

    String whereClause(List<Property> keys) {
        var where = new StringJoiner(" and ");
        for (var key : keys) where.add(sqlColumn(key) + " = ?");
        return where.toString();
    }

    String insertSql(List<Property> columns) {
        var names = new StringJoiner(", ");
        var values = new StringJoiner(", ");
        for (var column : columns) {
            names.add(sqlColumn(column));
            values.add("?");
        }
        return "insert into " + sqlTable() + " (" + names + ") values (" + values + ")";
    }

    String tableName() {
        return tableName;
    }

    Class<?> type() {
        return type;
    }

    List<Property> properties() {
        return properties;
    }

    Property propertyByColumn(String columnName) {
        return properties.stream()
                .filter(property -> normalize(property.columnName()).equals(normalize(columnName)))
                .findFirst()
                .orElse(null);
    }

    Property propertyByNameOrColumn(String name) {
        return properties.stream()
                .filter(property -> property.name().equals(name) || normalize(property.columnName()).equals(normalize(name)))
                .findFirst()
                .orElse(null);
    }

    private List<Property> fieldProperties(Class<?> type) {
        return FieldUtil.getFields(type, field -> mappedField(type, field)).stream()
                .map(field -> new FieldProperty(field.getName(), columnName(field), optionalColumn(type, field), field))
                .map(Property.class::cast)
                .toList();
    }

    private boolean mappedField(Class<?> ownerType, Field field) {
        return !Modifier.isStatic(field.getModifiers())
                && !Modifier.isTransient(field.getModifiers())
                && !SQLAnnotationSupport.ignored(ownerType, field)
                && columnMappedType(ownerType, field);
    }

    private List<Property> recordProperties(Class<?> type) {
        return List.of(type.getRecordComponents()).stream()
                .filter(component -> !SQLAnnotationSupport.ignored(component))
                .filter(this::columnMappedType)
                .map(component -> new RecordProperty(component.getName(), columnName(component),
                        SQLAnnotationSupport.optionalColumn(component), component))
                .map(Property.class::cast)
                .toList();
    }

    private boolean columnMappedType(Class<?> ownerType, Field field) {
        return ROMapper.isSimpleType(field.getType()) || SQLAnnotationSupport.jsonColumn(ownerType, field);
    }

    private boolean columnMappedType(RecordComponent component) {
        return ROMapper.isSimpleType(component.getType()) || SQLAnnotationSupport.jsonColumn(component);
    }

    private String columnName(Field field) {
        Column column = field.getAnnotation(Column.class);
        return column == null ? camelToSnake(field.getName()) : column.value();
    }

    private String columnName(RecordComponent component) {
        Column column = component.getAnnotation(Column.class);
        return column == null ? camelToSnake(component.getName()) : column.value();
    }

    private String camelToSnake(String value) {
        var result = new StringBuilder(value.length() + 4);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    result.append('_');
                }
                result.append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    private String normalize(String value) {
        return value == null ? "" : value.replace("_", "").toLowerCase();
    }

    private boolean optionalColumn(Class<?> ownerType, Field field) {
        return SQLAnnotationSupport.optionalColumn(ownerType, field);
    }

    interface Property {
        String name();

        String columnName();

        default boolean optionalColumn() {
            return false;
        }

        Object get(Object object);

        default void set(Object object, Object value) {
            throw new IllegalStateException("Property " + name() + " is not writable");
        }

        default boolean writable() {
            return false;
        }

        Class<?> type();
    }

    private record FieldProperty(String name, String columnName, boolean optionalColumn, Field field) implements Property {

        @Override
        public Object get(Object object) {
            return FieldUtil.getFieldValue(object, field);
        }

        @Override
        public void set(Object object, Object value) {
            FieldUtil.setFieldValue(object, field, value);
        }

        @Override
        public boolean writable() {
            return true;
        }

        @Override
        public Class<?> type() {
            return field.getType();
        }
    }

    private record RecordProperty(String name, String columnName, boolean optionalColumn,
                                  RecordComponent component) implements Property {

        @Override
        public Object get(Object object) {
            try {
                var accessor = component.getAccessor();
                accessor.setAccessible(true);
                return accessor.invoke(object);
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException("Could not read record component " + component.getName(), e);
            }
        }

        @Override
        public Class<?> type() {
            return component.getType();
        }
    }
}
