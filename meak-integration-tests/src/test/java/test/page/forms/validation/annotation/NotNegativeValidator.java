package test.page.forms.validation.annotation;


import dev.meak.UserContext;
import dev.meak.validation.Validator;
import dev.meak.validation.ValidatorException;

import java.lang.reflect.AnnotatedElement;

public class NotNegativeValidator implements Validator<Number> {
    public void validate(Number value, AnnotatedElement annotatedElement, UserContext userContext) throws ValidatorException {
        if (value == null) return;
        if (value.longValue() < 0) {
            throw new ValidatorException();
        }
    }
}