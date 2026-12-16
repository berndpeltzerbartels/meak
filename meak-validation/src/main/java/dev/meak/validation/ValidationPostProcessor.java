package dev.meak.validation;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import dev.meak.UserContext;
import dev.meak.context.Component;
import dev.meak.deserialize.DeserializationContext;
import dev.meak.deserialize.DeserializationPostProcessor;
import dev.meak.deserialize.InvalidValueError;
import dev.meak.deserialize.PostProcessingResults;
import dev.meak.utils.lang.ClassUtils;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Field;
import java.lang.reflect.Parameter;
import java.util.List;

@Component
@RequiredArgsConstructor
class ValidationPostProcessor implements DeserializationPostProcessor {

    private final List<Validator<?>> validators;

    @Override
    public void postProcess(@NonNull DeserializationContext deserializationContext, @NonNull Object value, @NonNull PostProcessingResults postProcessingResults) {
        var validateAnnotation = deserializationContext.getAnnotationClass().getAnnotation(Validate.class);
        var validatorClass = validateAnnotation.validatorClass();
        var validator = getValidator(validatorClass);
        try {
            validator.validate(value, deserializationContext.getTarget(), UserContext.getInstance());
        } catch (ValidatorException e) {
            postProcessingResults.add(new InvalidValueError(deserializationContext, validateAnnotation.messageKey(), validateAnnotation.globalMessageKey(), value, e.getMessageParameters()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Validator " + validatorClass + " in annotation " + deserializationContext.getAnnotationClass()
                    + " is not applicable to " + deserializationContext.getTarget());
        }
    }

    private Class<?> getTargetType(AnnotatedElement annotatedElement) {
        if (annotatedElement instanceof Class) {
            return (Class<?>) annotatedElement;
        }
        if (annotatedElement instanceof Field field) {
            return field.getType();
        }
        if (annotatedElement instanceof Parameter parameter) {
            return parameter.getType();
        }
        throw new IllegalArgumentException("Unsupported annotated element: " + annotatedElement);
    }

    @SuppressWarnings("unchecked")
    private <T> Validator<T> getValidator(Class<? extends Validator<?>> validatorClass) {
        return (Validator<T>) validators.stream()
                .filter(validatorClass::isInstance)
                .findFirst().orElseGet(() -> ClassUtils.newInstance(validatorClass));
    }
}
