package test.page.forms.validation.msg;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;

@Page("/allFormElements.html")
class AllFormElementsPage {

    @Action
    void save(@FormData("formObject") AllFormElementsModel formObject) {
        // This method is intentionally left empty to simulate a save action
        // The validation messages will be triggered by the mandatory fields in the model
    }
}
