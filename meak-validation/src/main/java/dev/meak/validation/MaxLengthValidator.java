package dev.meak.validation;

import dev.meak.UserContext;
import dev.meak.context.Component;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Map;

@Component
class MaxLengthValidator implements Validator<Object> {
    @Override
    public void validate(Object value, AnnotatedElement target, UserContext userContext) throws ValidatorException {
        if (value == null) return;
        int maximum = target.getAnnotation(MaxLength.class).value();
        if (value instanceof String text && text.length() > maximum
                || value instanceof Collection<?> items && items.size() > maximum
                || value instanceof Map<?, ?> map && map.size() > maximum
                || value.getClass().isArray() && Array.getLength(value) > maximum) {
            throw new ValidatorException(Map.of("maxLength", maximum));
        }
    }
}
