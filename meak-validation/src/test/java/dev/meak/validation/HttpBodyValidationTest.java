package dev.meak.validation;

import org.junit.jupiter.api.Test;
import dev.meak.UserContext;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.AnnotatedElement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HttpBodyValidationTest {
    record Mail(@Mandatory @EMail String from, @AllElementsMandatory List<@EMail String> to,
                @MaxLength(3) String subject) {}

    @Test
    void neverRequiresServerOnlyValuesFromTheClient() {
        record Account(@Mandatory String name, @dev.meak.ServerOnly @Mandatory String key) {}
        var validator = new HttpBodyValidation(new ValidationPostProcessor(List.of()));
        assertTrue(validator.validateBody(new Account("Ada", null)).isEmpty());
        assertEquals(List.of("name"), List.copyOf(validator.validateBody(new Account("", null)).keySet()));
    }

    @Test
    void validatesRecordAndIndividualRecipientsWithoutEchoingTheInput() {
        var validator = new HttpBodyValidation(new ValidationPostProcessor(List.of()));
        var errors = validator.validateBody(new Mail("   ", List.of("a@example.org", "invalid", " "), "long"));
        assertEquals(List.of("from", "to[1]", "to[2]", "subject"), List.copyOf(errors.keySet()));
        assertEquals(List.of("validation.mandatory"), errors.get("from"));
        assertEquals(List.of("validation.mandatory"), errors.get("to[2]"));
        assertTrue(validator.validateBody(new Mail("a@example.org", List.of("a@example.org"), "abc")).isEmpty());
        assertTrue(validator.validateBody(null).containsKey("$"));
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Validate(validatorClass = RecipientRule.class, messageKey = "recipient.required")
    @interface HasRecipient {}

    @HasRecipient
    record Recipients(String to, @AllElementsMandatory String[] copies) {}

    public static class RecipientRule implements Validator<Recipients> {
        public void validate(Recipients value, AnnotatedElement element, UserContext user) throws ValidatorException {
            if (value.to() == null && value.copies().length == 0) throw new ValidatorException();
        }
    }

    @Test
    void checksTheWholeBodyOnlyWhenItsFieldsAreValid() {
        var validator = new HttpBodyValidation(new ValidationPostProcessor(List.of()));
        var missing = validator.validateBody(new Recipients(null, new String[0]));
        assertEquals(List.of("recipient.required"), missing.get("$"));
        var invalid = validator.validateBody(new Recipients(null, new String[]{null}));
        assertEquals(List.of("copies[0]"), List.copyOf(invalid.keySet()));
        assertTrue(validator.validateBody(new Recipients("ok", new String[0])).isEmpty());
    }
}
