package dev.meak.http;

import com.google.gson.annotations.SerializedName;
import dev.meak.ServerOnly;
import dev.meak.utils.lang.FieldUtil;

import java.lang.reflect.Field;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Shared URL-encoded request and response metadata. */
record FormBindings(List<Binding> fields, Set<String> forbidden) {
    record Binding(Field field, String paramName, String encodedName) {}

    private static final ClassValue<FormBindings> CACHE = new ClassValue<>() {
        @Override
        protected FormBindings computeValue(Class<?> type) {
            var fields = new ArrayList<Binding>();
            var forbidden = new HashSet<String>();
            for (var field : FieldUtil.getAllFields(type)) {
                var alias = field.getAnnotation(SerializedName.class);
                String name = alias == null ? field.getName() : alias.value();
                if (field.isAnnotationPresent(ServerOnly.class)) {
                    forbidden.add(field.getName());
                    forbidden.add(name);
                    if (alias != null) Collections.addAll(forbidden, alias.alternate());
                } else {
                    field.setAccessible(true);
                    fields.add(new Binding(field, name, URLEncoder.encode(name, StandardCharsets.UTF_8)));
                }
            }
            return new FormBindings(List.copyOf(fields), Set.copyOf(forbidden));
        }
    };

    static FormBindings forType(Class<?> type) {
        return CACHE.get(type);
    }
}
