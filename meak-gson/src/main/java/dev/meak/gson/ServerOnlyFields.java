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

    // Gson normally ignores excluded input. Reject it instead, before binding the DTO.
    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
        Set<String> names = new HashSet<>();
        for (Class<?> c = type.getRawType(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (!field.isAnnotationPresent(ServerOnly.class)) continue;
                names.add(field.getName());
                SerializedName alias = field.getAnnotation(SerializedName.class);
                if (alias != null) {
                    names.add(alias.value());
                    Collections.addAll(names, alias.alternate());
                } else {
                    names.add(gson.fieldNamingStrategy().translateName(field));
                }
            }
        }
        if (names.isEmpty()) return null;

        var delegate = gson.getDelegateAdapter(this, type);
        var tree = gson.getAdapter(JsonElement.class);
        return new TypeAdapter<>() {
            @Override
            public T read(JsonReader in) throws IOException {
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
