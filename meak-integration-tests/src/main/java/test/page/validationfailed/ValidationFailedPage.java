package test.page.validationfailed;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.validation.ValidationFailedException;

@Page("/validation-failed.html")
class ValidationFailedPage {

    @ModelData
    String value() {
        return "loaded";
    }

    @Action
    void reject() {
        throw new ValidationFailedException("invalid.credentials.global")
                .addFieldMessage("/form/name", "validation.invalid");
    }
}
