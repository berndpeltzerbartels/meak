package dev.meak.server;

import dev.meak.FormData;
import dev.meak.utils.lang.FieldUtil;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Resolves business errors against the same form names used by the action binder. */
final class ValidationFieldPath {
    private static final Pattern FIELD = Pattern.compile("([^/\\[\\]]+)(?:\\[[0-9]+])?");

    private ValidationFieldPath() {}

    static String resolve(ControllerWrapper controller, String action, String field) {
        var method = controller.getActionMethods().get(action).getMethod();
        Map<String, Class<?>> forms = new LinkedHashMap<>();
        for (var parameter : method.getParameters()) {
            var form = parameter.getAnnotation(FormData.class);
            if (form != null) forms.put(form.value(), parameter.getType());
        }
        if (forms.isEmpty()) {
            for (var provider : controller.getFormDataMethods()) {
                provider.getFormDataKey().ifPresent(key -> forms.put(key, provider.getMethod().getReturnType()));
            }
        }
        return resolve(method, forms, field);
    }

    static String resolve(Method method, Map<String, Class<?>> forms, String field) {
        String path = field;
        if (!field.startsWith("/")) {
            if (forms.size() != 1) throw invalid(method, forms, field, "Expected exactly one form for a relative field");
            path = "/" + forms.keySet().iterator().next() + "/" + field;
        }
        String[] parts = path.substring(1).split("/", -1);
        Class<?> type = forms.get(parts[0]);
        if (type == null || parts.length < 2) throw invalid(method, forms, field, "Unknown form or missing field");
        for (int i = 1; i < parts.length; i++) {
            var match = FIELD.matcher(parts[i]);
            if (!match.matches()) throw invalid(method, forms, field, "Invalid field segment");
            var property = FieldUtil.getFields(type, f -> f.getName().equals(match.group(1))
                    && !Modifier.isStatic(f.getModifiers()) && !f.isSynthetic()).stream().findFirst();
            if (property.isEmpty()) throw invalid(method, forms, field, "Unknown field on " + type.getName());
            type = property.get().getType();
            if (parts[i].endsWith("]")) {
                type = elementType(type, property.get().getGenericType());
                if (type == null) throw invalid(method, forms, field, "Expected an array or typed collection");
            }
        }
        return path;
    }

    private static Class<?> elementType(Class<?> type, Type generic) {
        if (type.isArray()) return type.getComponentType();
        if (Collection.class.isAssignableFrom(type) && generic instanceof ParameterizedType p
                && p.getActualTypeArguments()[0] instanceof Class<?> element) return element;
        return null;
    }

    private static IllegalArgumentException invalid(Method method, Map<String, Class<?>> forms, String field, String reason) {
        return new IllegalArgumentException(reason + " in ValidationFailedException for " + method.getDeclaringClass().getName()
                + "." + method.getName() + ": '" + field + "'. Available forms: " + forms.keySet()
                + ". Use /form/field or /form/address/street.");
    }
}
