package dev.meak.deserialize;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import lombok.NonNull;
import lombok.SneakyThrows;
import dev.meak.*;
import dev.meak.context.Component;
import dev.meak.validation.Mandatory;

import java.io.StringReader;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static dev.meak.deserialize.DefaultDeserializationErrorType.CONVERSION_ERROR;
import static dev.meak.deserialize.DefaultDeserializationErrorType.MISSING_MANDATORY_PROPERTY;

@Component
@SuppressWarnings("rawtypes")
public class MainDeserializer {

    private final List<JsonDeserializer<?>> deserializers;
    private final PostProcessing deserializationPostProcessing;

    public MainDeserializer(@NonNull List<JsonDeserializer<?>> deserializers, @NonNull PostProcessing postProcessing) {
        this.deserializers = deserializers;
        this.deserializationPostProcessing = postProcessing;
        deserializers.sort(Comparator.reverseOrder());
    }


    public Object deserialize(@NonNull String value,
                              @NonNull AnnotatedElement target,
                              @NonNull UserContext userContext,
                              @NonNull PostProcessingResults postProcessingResults) {
        var reader = new JsonReader(new StringReader(value));
        reader.setLenient(true);
        var path = "/" + getName(target);
        // Nested properties have already been checked by ObjectDeserializer's cached binding.
        if (target.isAnnotationPresent(ServerOnly.class)) {
            denyServerOnly(reader, path, target, userContext, postProcessingResults);
            return null;
        }
        return deserialize(reader, path, target, userContext, postProcessingResults).orElse(null);
    }

    @SneakyThrows
    static void denyServerOnly(JsonReader reader, String path, AnnotatedElement target, UserContext userContext,
                               PostProcessingResults results) {
        reader.skipValue();
        var context = new DeserializationContext(path, target, ServerOnly.class, userContext);
        results.add(new AccessDeniedError(context, "Cannot submit a @ServerOnly field", false));
    }

    @SneakyThrows
    Optional<?> deserialize(@NonNull JsonReader reader, @NonNull String path, @NonNull AnnotatedElement target, @NonNull UserContext userContext, @NonNull PostProcessingResults postProcessingResults) {
        if (reader.peek().equals(JsonToken.NULL)) {
            reader.nextNull();
            if (target.isAnnotationPresent(Mandatory.class)) {
                var context = new DeserializationContext(path, target, Mandatory.class, userContext);
                postProcessingResults.add(new InvalidValueError(context, MISSING_MANDATORY_PROPERTY.getMessageKey(), MISSING_MANDATORY_PROPERTY.getGlobalMessageKey(), null));
            }
            return Optional.empty();
        }
        Optional<?> value;
        try {
            value = getDeserializer(reader, target).deserialize(reader, path, target, userContext, this, postProcessingResults);
            if (target.isAnnotationPresent(Mandatory.class)
                    && (value.isEmpty() || value.get() instanceof String text && text.isBlank())) {
                var context = new DeserializationContext(path, target, Mandatory.class, userContext);
                postProcessingResults.add(new InvalidValueError(context, MISSING_MANDATORY_PROPERTY.getMessageKey(), MISSING_MANDATORY_PROPERTY.getGlobalMessageKey(), null));
            }
            value.ifPresent(o -> deserializationPostProcessing.postProcess(path, o, target, userContext, postProcessingResults));
            return value;
        } catch (DeserializationException e) {
            var context = new DeserializationContext(path, target, NoAnnotation.class, userContext);
            postProcessingResults.add(new InvalidValueError(context, CONVERSION_ERROR.getMessageKey(), CONVERSION_ERROR.getGlobalMessageKey(), e.getUserInput()));
            return Optional.empty();
        }

    }

    <D extends JsonDeserializer<?>> D getDeserializer(Class<D> deserializerClass) {
        for (var candidate : deserializers) {
            if (candidate.getClass() == deserializerClass) return deserializerClass.cast(candidate);
        }
        throw new IllegalArgumentException("No deserializer found for " + deserializerClass);
    }

    @SneakyThrows
    private JsonDeserializer<?> getDeserializer(@NonNull JsonReader reader, @NonNull AnnotatedElement target) {
        var token = reader.peek();
        for (var candidate : deserializers) {
            if (candidate.matches(token, target)) return candidate;
        }
        throw new IllegalArgumentException("No deserializer found for " + target);
    }

    private String getName(AnnotatedElement target) {
        if (target.isAnnotationPresent(ModelData.class)) {
            return target.getAnnotation(ModelData.class).value();
        }
        if (target.isAnnotationPresent(FormData.class)) {
            return target.getAnnotation(FormData.class).value();
        }
        if (target.isAnnotationPresent(QueryParameter.class)) {
            return target.getAnnotation(QueryParameter.class).value();
        }
        if (target.isAnnotationPresent(ActionParameter.class)) {
            return target.getAnnotation(ActionParameter.class).value();
        }
        if (target.isAnnotationPresent(FrontletParameter.class)) {
            return target.getAnnotation(FrontletParameter.class).value();
        }
        if (target.isAnnotationPresent(ModalParameter.class)) {
            return target.getAnnotation(ModalParameter.class).value();
        }
        if (target instanceof Field field) {
            return field.getName();
        }
        if (target instanceof java.lang.reflect.Parameter parameter) {
            return parameter.getName();
        }
        if (target instanceof Class<?> clazz) {
            return clazz.getSimpleName();
        }
        throw new IllegalArgumentException("Unsupported target type: " + target.getClass());
    }
}
