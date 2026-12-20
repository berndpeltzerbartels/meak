package dev.meak.validation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Limits String.length(), the number of collection or array elements, or the number of map entries.
 * Use {@code @Mandatory} separately when a value is required.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Validate(validatorClass = MaxLengthValidator.class, messageKey = "validation.maxLength")
public @interface MaxLength {
    int value();
}
