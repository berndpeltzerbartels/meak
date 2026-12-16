package test.page.toastmessages;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.ToastLevel;
import dev.meak.ToastMessages;

@Page("/toast-messages-parameter.html")
class ToastMessagesParameterPage {

    @FormData("form")
    ToastMessagesParameterFormData form() {
        var formData = new ToastMessagesParameterFormData();
        formData.setValue("initial");
        return formData;
    }

    @ModelData("modelResult")
    String modelResult() {
        return "main-loaded";
    }

    @Action("save")
    void save(@FormData("form") ToastMessagesParameterFormData formData, ToastMessages toastMessages) {
        toastMessages.show("Saved " + formData.getValue(), ToastLevel.SUCCESS);
    }
}
