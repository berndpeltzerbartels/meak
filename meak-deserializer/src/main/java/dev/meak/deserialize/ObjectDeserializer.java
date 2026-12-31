package dev.meak.deserialize;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import lombok.RequiredArgsConstructor;
import dev.meak.OwnershipGuard;
import dev.meak.ServerOnly;
import dev.meak.UserContext;
import dev.meak.context.Component;
import dev.meak.utils.lang.ClassUtils;
import dev.meak.utils.lang.CollectionUtils;
import dev.meak.utils.lang.FieldUtil;
import dev.meak.validation.Mandatory;

import java.io.IOException;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static dev.meak.deserialize.DefaultDeserializationErrorType.MISSING_MANDATORY_PROPERTY;

@Component
@RequiredArgsConstructor
class ObjectDeserializer implements JsonDeserializer<Object> {

    private final List<OwnershipGuard<?>> ownershipGuards;

    @Override
    public boolean matches(JsonToken token, AnnotatedElement target) {
        return token.equals(JsonToken.BEGIN_OBJECT);
    }

    @Override
    public Optional<Object> deserialize(JsonReader reader,
                                        String path,
                                        AnnotatedElement target,
                                        UserContext userContext,
                                        MainDeserializer mainDeserializer,
                                        PostProcessingResults results) throws IOException {
        var objectType = getType(target);
        if (objectType.isRecord()) {
            try {
                return deserializeRecord(objectType, reader, path, target, userContext, mainDeserializer, results);
            } catch (IOException | IllegalAccessException | InstantiationException | NoSuchMethodException |
                     InvocationTargetException e) {
                throw new RuntimeException("Error deserializing record: " + objectType.getName(), e);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        } else {
            return deserializeObject(objectType, reader, path, target, userContext, mainDeserializer, results);
        }
    }

    private Optional<Object> deserializeObject(Class<?> objectType,
                                               JsonReader reader,
                                               String path,
                                               AnnotatedElement target,
                                               UserContext userContext,
                                               MainDeserializer mainDeserializer,
                                               PostProcessingResults results) throws IOException {
        var o = ClassUtils.newInstance(objectType);
        var mandatoryFields = getMandatoryFields(objectType);
        var fieldMap = fieldMap(objectType);
        reader.beginObject();
        while (reader.hasNext()) {
            var name = reader.nextName();
            if (!fieldMap.containsKey(name)) {
                throw new IllegalArgumentException("no field named '" + name + "' present in " + o.getClass());
            }
            var field = fieldMap.get(name);
            mandatoryFields.remove(field);
            mainDeserializer.deserialize(reader, path(path, field), field, userContext, results)
                    .ifPresent(fieldValue -> FieldUtil.setFieldValue(o, field, fieldValue));
        }
        reader.endObject();
        // We need this in case the field is not present in the JSON:
        mandatoryFields.forEach(field -> {
            var context = new DeserializationContext(path(path, field), field, Mandatory.class, userContext);
            results.add(new InvalidValueError(context, MISSING_MANDATORY_PROPERTY.getMessageKey(), MISSING_MANDATORY_PROPERTY.getGlobalMessageKey(), o));
        });
        var object = fixEmptyArrays(o);
        new OwnershipCheck(ownershipGuards).checkObject(path, target, object, userContext, results);
        return Optional.of(object);
    }


    private Optional<Object> deserializeRecord(Class<?> clazz,
                                               JsonReader reader,
                                               String path,
                                               AnnotatedElement target,
                                               UserContext userContext,
                                               MainDeserializer mainDeserializer,
                                               PostProcessingResults results) throws IOException, IllegalAccessException, InstantiationException, NoSuchMethodException, InvocationTargetException {
        Map<String, RecordComponent> components = Arrays.stream(clazz.getRecordComponents())
                .collect(Collectors.toMap(RecordComponent::getName, Function.identity()));

        Map<String, Object> values = new HashMap<>();

        reader.beginObject();
        while (reader.peek() != JsonToken.END_OBJECT) {
            String name = reader.nextName();
            RecordComponent component = components.get(name);
            if (component == null) {
                reader.skipValue();
                continue;
            }
            Object value = mainDeserializer.deserialize(reader, path(path, component), component, userContext, results).orElse(null);
            if (!component.isAnnotationPresent(ServerOnly.class)) values.put(name, value);
        }
        reader.endObject();

        // Collect mandatory component names for validation
        Set<String> mandatoryComponentNames = Arrays.stream(clazz.getRecordComponents())
                .filter(c -> !c.isAnnotationPresent(ServerOnly.class))
                .filter(c -> c.isAnnotationPresent(Mandatory.class) || (c.getType().isPrimitive() && !c.getType().equals(Boolean.TYPE)))
                .map(RecordComponent::getName)
                .collect(Collectors.toSet());

        Object[] args = new Object[components.size()];
        Class<?>[] types = new Class<?>[components.size()];
        int i = 0;
        for (RecordComponent component : clazz.getRecordComponents()) {
            String componentName = component.getName();
            Class<?> componentType = component.getType();

            if (values.containsKey(componentName)) {
                // Unchecked checkboxes are sent as null. A primitive record component cannot receive null.
                Object value = values.get(componentName);
                args[i] = componentType == boolean.class && value == null ? Boolean.FALSE : value;
            } else {
                // Missing field - check if mandatory
                if (mandatoryComponentNames.contains(componentName)) {
                    var context = new DeserializationContext(path + "/" + componentName, component, Mandatory.class, userContext);
                    results.add(new InvalidValueError(context, MISSING_MANDATORY_PROPERTY.getMessageKey(), MISSING_MANDATORY_PROPERTY.getGlobalMessageKey(), null));
                }

                // Provide default value for constructor
                if (componentType.isPrimitive()) {
                    // Default values for primitives
                    if (componentType == int.class) args[i] = 0;
                    else if (componentType == long.class) args[i] = 0L;
                    else if (componentType == double.class) args[i] = 0.0;
                    else if (componentType == float.class) args[i] = 0.0f;
                    else if (componentType == boolean.class) args[i] = false;
                    else if (componentType == byte.class) args[i] = (byte) 0;
                    else if (componentType == short.class) args[i] = (short) 0;
                    else if (componentType == char.class) args[i] = '\0';
                } else {
                    // null for reference types
                    args[i] = null;
                }
            }
            types[i] = componentType;
            i++;
        }

        Constructor<?> constructor = clazz.getDeclaredConstructor(types);
        constructor.setAccessible(true);
        var record = constructor.newInstance(args);
        new OwnershipCheck(ownershipGuards).checkObject(path, target, record, userContext, results);
        return Optional.of(record);
    }


    private Set<Field> getMandatoryFields(Class<?> objectType) {
        return FieldUtil.getAllFields(objectType).stream()
                .filter(f -> !f.isAnnotationPresent(ServerOnly.class))
                .filter(f -> f.isAnnotationPresent(Mandatory.class) || (f.getType().isPrimitive() && !f.getType().equals(Boolean.TYPE)))
                .collect(Collectors.toSet());
    }

    @Override
    public DeserializerPriority getPriority() {
        return DeserializerPriority.FRAMEWORK_LOW;
    }

    private Map<String, Field> fieldMap(Class<?> objectType) {
        return FieldUtil.getAllFields(objectType).stream().collect(Collectors.toMap(Field::getName, Function.identity()));
    }

    private String path(String path, Field field) {
        return path + "/" + getName(field);
    }

    private String path(String path, RecordComponent component) {
        return path + "/" + component.getName();
    }

    @SuppressWarnings("unchecked")
    private Object fixEmptyArrays(Object o) {
        for (Field field : FieldUtil.getAllFields(o.getClass())) {
            if (field.isAnnotationPresent(ServerOnly.class)) continue;
            if (field.getType().isArray() && FieldUtil.getFieldValue(o, field) == null) {
                field.setAccessible(true);
                FieldUtil.setFieldValue(o, field, Array.newInstance(field.getType().getComponentType(), 0));

            } else if (Collection.class.isAssignableFrom(field.getType()) && FieldUtil.getFieldValue(o, field) == null) {
                Class<? extends Collection<?>> fieldType = (Class<? extends Collection<?>>) field.getType();
                FieldUtil.setFieldValue(o, field, CollectionUtils.emptyInstance(fieldType));
            }
        }
        return o;
    }


}
