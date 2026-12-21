package test.page.validationfailed;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.PageResponse;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.validation.ValidationFailedException;

@Page("/validation-failed.html")
class ValidationFailedPage {

    static class Registration {
        String passwordRepeat;
    }

    @FormData("registration")
    Registration registration() {
        return new Registration();
    }

    @Action
    PageResponse submit(@FormData("registration") Registration registration) {
        throw new ValidationFailedException("passwordRepeat", "validation.invalid");
    }

    @ModelData
    String value() {
        return "loaded";
    }

    @Action
    void reject() {
        throw new ValidationFailedException("invalid.credentials.global")
                .addFieldMessage("/registration/passwordRepeat", "validation.invalid");
    }
}
