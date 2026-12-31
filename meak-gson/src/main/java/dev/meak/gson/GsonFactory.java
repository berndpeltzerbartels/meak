package dev.meak.gson;

import com.google.gson.*;
import io.goodforgod.gson.configuration.GsonConfiguration;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Bean;
import dev.meak.context.Component;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

@Component
@RequiredArgsConstructor
public class GsonFactory {

    @Bean
    public GsonProvider gsonProvider(Gson gson) {
        return new GsonProviderImpl(gson);
    }

    @Bean
    @Deprecated// TODO alle Injektionen von Gson durch Wrapper ersetzen und diese Bean löschen
    public Gson gson() {
        var protectedFields = new ServerOnlyFields();
        return new GsonConfiguration().builder()
                .setExclusionStrategies(protectedFields)
                .registerTypeAdapterFactory(protectedFields)
                .serializeNulls() // Enable null serialization for SessionStorage deletion behavior
                .registerTypeAdapter(Duration.class, new JsonSerializer<Duration>() {
                    @Override
                    public JsonElement serialize(Duration src, java.lang.reflect.Type typeOfSrc, JsonSerializationContext context) {
                        return new JsonPrimitive(src.toString());
                    }
                })
                .registerTypeAdapter(Duration.class, new JsonDeserializer<Duration>() {
                    @Override
                    public Duration deserialize(JsonElement json, java.lang.reflect.Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
                        return Duration.parse(json.getAsString());
                    }
                })
                .registerTypeAdapter(JsonMap.class, new JsonMapTypeAdapter())
                .registerTypeHierarchyAdapter(Enum.class, new JsonSerializer<Enum<?>>() {
                    @Override
                    public JsonElement serialize(Enum<?> src, Type typeOfSrc, JsonSerializationContext context) {
                        var layout = ENUMS.get(src.getClass());
                        if (!layout.structured()) return new JsonPrimitive(src.name());
                        var obj = new JsonObject();
                        obj.addProperty("name", src.name());
                        for (var getter : layout.getters()) {
                            try {
                                obj.add(getter.name(), context.serialize(getter.method().invoke(src)));
                            } catch (Exception ignored) {
                                // Preserve the existing behavior for failing getters.
                            }
                        }
                        return obj;
                    }
                })
                .create();
    }

    private record Getter(String name, Method method) {}
    private record EnumLayout(boolean structured, List<Getter> getters) {}

    private static final ClassValue<EnumLayout> ENUMS = new ClassValue<>() {
        @Override
        protected EnumLayout computeValue(Class<?> type) {
            boolean structured = false;
            var hidden = new HashSet<String>();
            for (Class<?> c = type; c != Enum.class; c = c.getSuperclass()) {
                for (var field : c.getDeclaredFields()) {
                    if (field.isAnnotationPresent(dev.meak.ServerOnly.class)) hidden.add(field.getName());
                    if (c == type && !field.isSynthetic() && !field.isEnumConstant()
                            && !Modifier.isStatic(field.getModifiers())) structured = true;
                }
            }
            if (!structured) return new EnumLayout(false, List.of());
            var getters = new ArrayList<Getter>();
            for (var method : type.getMethods()) {
                if (!isGetter(method) || isEnumBuiltInMethod(method)) continue;
                String name = getPropertyName(method);
                if (!hidden.contains(name)) getters.add(new Getter(name, method));
            }
            return new EnumLayout(true, List.copyOf(getters));
        }
    };

    /**
     * Checks if a method is a getter (public, no parameters, non-void return, starts with get/is).
     */
    private static boolean isGetter(Method method) {
        if (!Modifier.isPublic(method.getModifiers())) {
            return false;
        }
        if (method.getParameterCount() != 0) {
            return false;
        }
        if (method.getReturnType() == void.class) {
            return false;
        }
        String name = method.getName();
        return (name.startsWith("get") && name.length() > 3) ||
                (name.startsWith("is") && name.length() > 2);
    }

    /**
     * Checks if a method is a built-in enum method (name, ordinal, etc.).
     */
    private static boolean isEnumBuiltInMethod(Method method) {
        String name = method.getName();
        return "name".equals(name) ||
                "ordinal".equals(name) ||
                "getDeclaringClass".equals(name) ||
                "getClass".equals(name);
    }

    /**
     * Extracts property name from getter method name.
     */
    private static String getPropertyName(Method method) {
        String name = method.getName();
        if (name.startsWith("get")) {
            return Character.toLowerCase(name.charAt(3)) + name.substring(4);
        } else if (name.startsWith("is")) {
            return Character.toLowerCase(name.charAt(2)) + name.substring(3);
        }
        return name;
    }
}