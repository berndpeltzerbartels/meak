package dev.meak.validation;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Array;
import java.util.List;
import java.util.Set;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MaxLengthValidatorTest {
    @MaxLength(1) Object value;

    @Test
    void checksStringsCollectionsMapsAndArraysAtTheBoundary() throws Exception {
        var validator = new MaxLengthValidator();
        var field = getClass().getDeclaredField("value");
        validator.validate(null, field, null);
        for (Object ok : List.of("", "x", List.of(1), Set.of(1), Map.of("a",1)))
            validator.validate(ok, field, null);
        for (Object longValue : List.of("xy", List.of(1,2), Set.of(1,2), Map.of("a",1,"b",2))) {
            var failure = assertThrows(ValidatorException.class, () -> validator.validate(longValue,field,null));
            assertEquals(1, failure.getMessageParameters().get("maxLength"));
        }
    }

    @Test
    void checksEveryPrimitiveArrayAndReferenceArrays() throws Exception {
        var validator = new MaxLengthValidator();
        var field = getClass().getDeclaredField("value");
        for (var type : List.of(boolean.class, byte.class, short.class, int.class, long.class,
                char.class, float.class, double.class, String.class, int[].class)) {
            validator.validate(Array.newInstance(type, 1), field, null);
            assertThrows(ValidatorException.class,
                    () -> validator.validate(Array.newInstance(type, 2), field, null), type.getName());
        }
    }
}
