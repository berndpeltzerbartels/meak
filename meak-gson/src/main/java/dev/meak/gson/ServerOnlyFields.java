package dev.meak.gson;

import com.google.gson.ExclusionStrategy;
import com.google.gson.FieldAttributes;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dev.meak.ServerOnly;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

final class ServerOnlyFields implements ExclusionStrategy, TypeAdapterFactory {
    @Override
    public boolean shouldSkipField(FieldAttributes field) {
        return field.getAnnotation(ServerOnly.class) != null;
    }

    @Override
    public boolean shouldSkipClass(Class<?> type) {
        return false;
    }

    // Cache the empty result too, across parameterizations and Gson instances.
    // JSON names depend on the Gson configuration, so resolve them in create().
    private static final ClassValue<List<Field>> PROTECTED = new ClassValue<>() {
        @Override
        protected List<Field> computeValue(Class<?> type) {
            var fields = new ArrayList<Field>();
            for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    if (field.isAnnotationPresent(ServerOnly.class)) fields.add(field);
                }
            }
            return List.copyOf(fields);
        }
    };

    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
        var fields = PROTECTED.get(type.getRawType());
        if (fields.isEmpty()) return null;

        var keys = new HashSet<String>();
        for (Field field : fields) {
            keys.add(field.getName());
            SerializedName alias = field.getAnnotation(SerializedName.class);
            if (alias != null) {
                keys.add(alias.value());
                Collections.addAll(keys, alias.alternate());
            } else {
                keys.add(gson.fieldNamingStrategy().translateName(field));
            }
        }
        var names = Set.copyOf(keys);
        var delegate = gson.getDelegateAdapter(this, type);
        var tree = gson.getAdapter(JsonElement.class);
        return new TypeAdapter<>() {
            @Override
            public T read(JsonReader in) throws IOException {
                if (in instanceof HttpJsonReader reader) return reader.readProtected(delegate, names);
                // Callers of Gson.fromJson directly supply a standard reader with no name hook.
                JsonElement input = tree.read(in);
                if (input.isJsonObject() && !Collections.disjoint(names, input.getAsJsonObject().keySet())) {
                    throw new ServerOnlyInputException();
                }
                return delegate.fromJsonTree(input);
            }

            @Override
            public void write(JsonWriter out, T value) throws IOException {
                delegate.write(out, value);
            }
        };
    }
}
