package dev.meak.validation;

import dev.meak.ServerOnly;
import dev.meak.UserContext;
import dev.meak.context.Component;
import lombok.RequiredArgsConstructor;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.AnnotatedParameterizedType;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Validate the bound DTO without serializing it back through a form or echoing submitted data. */
@Component
@RequiredArgsConstructor
class HttpBodyValidation implements RequestBodyValidator {
    private final ValidationPostProcessor constraints;

    private static final ClassValue<List<Field>> INPUT_FIELDS = new ClassValue<>() {
        @Override
        protected List<Field> computeValue(Class<?> bodyType) {
            var fields = new ArrayList<Field>();
            for (Class<?> type = bodyType; type != null && !type.getPackageName().startsWith("java."); type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (field.isAnnotationPresent(ServerOnly.class)) continue;
                    if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers()) || field.isSynthetic()) continue;
                    field.setAccessible(true);
                    fields.add(field);
                }
            }
            return List.copyOf(fields);
        }
    };

    @Override
    public Map<String, List<String>> validateBody(Object body) {
        var errors = new LinkedHashMap<String, List<String>>();
        if (body == null) return Map.of("$", List.of("validation.mandatory"));
        for (Field field : INPUT_FIELDS.get(body.getClass())) {
            try {
                Object value = field.get(body);
                String name = field.getName();
                if (field.isAnnotationPresent(Mandatory.class) && missing(value)) {
                    add(errors, name, "validation.mandatory");
                    continue;
                }
                if (value == null) continue;
                check(field, value, name, errors);
                if (value instanceof Object[] array && field.isAnnotationPresent(AllElementsMandatory.class)) {
                    for (int i = 0; i < array.length; i++) {
                        if (missing(array[i])) add(errors, name + "[" + i + "]", "validation.mandatory");
                    }
                }
                if (value instanceof Collection<?> items) {
                    var element = field.getAnnotatedType() instanceof AnnotatedParameterizedType generic
                            ? generic.getAnnotatedActualTypeArguments()[0] : null;
                    int index = 0;
                    for (Object item : items) {
                        String path = name + "[" + index++ + "]";
                        if (missing(item) && field.isAnnotationPresent(AllElementsMandatory.class)) {
                            add(errors, path, "validation.mandatory");
                        } else if (item != null && element != null) {
                            check(element, item, path, errors);
                        }
                    }
                }
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Cannot validate " + field, e);
            }
        }
        if (errors.isEmpty()) check(body.getClass(), body, "$", errors);
        return errors;
    }

    private static boolean missing(Object value) {
        return value == null || value instanceof String text && text.isBlank()
                || value instanceof Collection<?> items && items.isEmpty()
                || value.getClass().isArray() && Array.getLength(value) == 0;
    }

    private void check(AnnotatedElement target, Object value, String path, Map<String, List<String>> errors) {
        for (var annotation : target.getAnnotations()) {
            Validate rule = annotation.annotationType().getAnnotation(Validate.class);
            if (rule == null) continue;
            try {
                constraints.getValidator(rule.validatorClass()).validate(value, target, UserContext.getInstance());
            } catch (ValidatorException failure) {
                add(errors, path, rule.messageKey().isBlank() ? annotation.annotationType().getSimpleName() : rule.messageKey());
            }
        }
    }

    private static void add(Map<String, List<String>> errors, String path, String key) {
        errors.computeIfAbsent(path, ignored -> new ArrayList<>()).add(key);
    }
}
