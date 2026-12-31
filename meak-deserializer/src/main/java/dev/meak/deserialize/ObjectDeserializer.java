package dev.meak.deserialize;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import dev.meak.OwnershipGuard;
import dev.meak.ServerOnly;
import dev.meak.UserContext;
import dev.meak.context.Component;
import dev.meak.utils.lang.ClassUtils;
import dev.meak.utils.lang.CollectionUtils;
import dev.meak.utils.lang.FieldUtil;
import dev.meak.validation.Mandatory;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.lang.reflect.*;
import java.util.*;

import static dev.meak.deserialize.DefaultDeserializationErrorType.MISSING_MANDATORY_PROPERTY;

@Component
@RequiredArgsConstructor
class ObjectDeserializer implements JsonDeserializer<Object> {

    private final List<OwnershipGuard<?>> ownershipGuards;

    private record Property(String name, AnnotatedElement target, int argument, int requiredIndex,
                            boolean serverOnly) {}

    // Only metadata is shared. Each invocation gets its own constructor arguments and presence flags.
    private static final class Binding {
        final Map<String, Property> properties = new HashMap<>();
        final List<Property> required = new ArrayList<>();
        final List<Field> containers = new ArrayList<>();
        final Constructor<?> constructor;
        final Object[] defaults;

        Binding(Class<?> type) throws NoSuchMethodException {
            if (type.isRecord()) {
                var components = type.getRecordComponents();
                var types = new Class<?>[components.length];
                defaults = new Object[components.length];
                for (int i = 0; i < components.length; i++) {
                    var component = components[i];
                    types[i] = component.getType();
                    if (types[i].isPrimitive()) defaults[i] = Array.get(Array.newInstance(types[i], 1), 0);
                    add(component.getName(), component, types[i], i);
                }
                constructor = type.getDeclaredConstructor(types);
                constructor.setAccessible(true);
            } else {
                Constructor<?> noArgs;
                try {
                    noArgs = type.getDeclaredConstructor();
                    noArgs.setAccessible(true);
                } catch (NoSuchMethodException e) {
                    noArgs = null; // Preserve ClassUtils' fallback for classes with parameterized constructors.
                }
                constructor = noArgs;
                defaults = null;
                for (Field field : FieldUtil.getAllFields(type)) {
                    var property = add(field.getName(), field, field.getType(), -1);
                    if (!property.serverOnly() && (field.getType().isArray() || Collection.class.isAssignableFrom(field.getType()))) {
                        containers.add(field);
                    }
                }
            }
        }

        Object construct(Object[] args) {
            try {
                return constructor.newInstance(args);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Error deserializing " + constructor.getDeclaringClass(), e);
            }
        }

        private Property add(String name, AnnotatedElement target, Class<?> type, int argument) {
            boolean serverOnly = target.isAnnotationPresent(ServerOnly.class);
            boolean mandatory = !serverOnly && (target.isAnnotationPresent(Mandatory.class)
                    || (type.isPrimitive() && type != boolean.class));
            var property = new Property(name, target, argument, mandatory ? required.size() : -1, serverOnly);
            if (properties.put(name, property) != null) throw new IllegalStateException("Duplicate field " + name);
            if (mandatory) required.add(property);
            return property;
        }
    }

    private static final ClassValue<Binding> BINDINGS = new ClassValue<>() {
        @Override
        protected Binding computeValue(Class<?> type) {
            try {
                return new Binding(type);
            } catch (NoSuchMethodException e) {
                throw new IllegalStateException("Missing canonical constructor for " + type, e);
            }
        }
    };

    @Override
    public boolean matches(JsonToken token, AnnotatedElement target) {
        return token == JsonToken.BEGIN_OBJECT;
    }

    @Override
    public Optional<Object> deserialize(JsonReader reader, String path, AnnotatedElement target,
                                        UserContext userContext, MainDeserializer mainDeserializer,
                                        PostProcessingResults results) throws IOException {
        var type = getType(target);
        var binding = BINDINGS.get(type);
        boolean record = binding.defaults != null;
        Object object = null;
        if (!record) object = binding.constructor == null ? ClassUtils.newInstance(type) : binding.construct(null);
        Object[] args = record ? binding.defaults.clone() : null;
        boolean[] present = binding.required.isEmpty() ? null : new boolean[binding.required.size()];

        reader.beginObject();
        while (reader.hasNext()) {
            var name = reader.nextName();
            var property = binding.properties.get(name);
            if (property == null) {
                if (!record) throw new IllegalArgumentException("no field named '" + name + "' present in " + type);
                reader.skipValue();
                continue;
            }
            if (property.requiredIndex() >= 0) {
                // @Mandatory handles explicit null in MainDeserializer. Implicitly required
                // primitive components also need an error when the supplied value is null.
                present[property.requiredIndex()] = reader.peek() != JsonToken.NULL
                        || property.target().isAnnotationPresent(Mandatory.class);
            }
            String fieldPath = path + "/" + name;
            if (property.serverOnly()) {
                MainDeserializer.denyServerOnly(reader, fieldPath, property.target(), userContext, results);
                continue;
            }
            var value = mainDeserializer.deserialize(reader, fieldPath, property.target(), userContext, results).orElse(null);
            if (record) {
                // A primitive component cannot receive null, including an unchecked checkbox.
                int index = property.argument();
                args[index] = value == null ? binding.defaults[index] : value;
            } else if (value != null) {
                FieldUtil.setFieldValue(object, (Field) property.target(), value);
            }
        }
        reader.endObject();

        for (int i = 0; i < binding.required.size(); i++) {
            if (present[i]) continue;
            var missing = binding.required.get(i);
            var context = new DeserializationContext(path + "/" + missing.name(), missing.target(), Mandatory.class, userContext);
            results.add(new InvalidValueError(context, MISSING_MANDATORY_PROPERTY.getMessageKey(),
                    MISSING_MANDATORY_PROPERTY.getGlobalMessageKey(), object));
        }
        if (record) {
            object = binding.construct(args);
        } else {
            for (int i = 0; i < binding.containers.size(); i++) {
                initializeContainer(object, binding.containers.get(i));
            }
        }
        new OwnershipCheck(ownershipGuards).checkObject(path, target, object, userContext, results);
        return Optional.of(object);
    }

    @SuppressWarnings("unchecked")
    private static void initializeContainer(Object object, Field field) {
        if (FieldUtil.getFieldValue(object, field) != null) return;
        var type = field.getType();
        FieldUtil.setFieldValue(object, field, type.isArray() ? Array.newInstance(type.getComponentType(), 0)
                : CollectionUtils.emptyInstance((Class<? extends Collection<?>>) type));
    }

    @Override
    public DeserializerPriority getPriority() {
        return DeserializerPriority.FRAMEWORK_LOW;
    }
}
