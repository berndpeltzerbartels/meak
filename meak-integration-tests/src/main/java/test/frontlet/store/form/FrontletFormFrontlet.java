package test.frontlet.store.form;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.SessionStorage;
import dev.meak.Frontlet;

@Frontlet
class FrontletFormFrontlet {

    @Action("increment-form")
    void incrementForm(@FormData("formData") FormDataObject formData, @SessionStorage("counter") Counter counter) {
        // Increment by the form value (default to 1 if empty)
        int increment = formData.incrementValue != null && !formData.incrementValue.isEmpty() ?
                Integer.parseInt(formData.incrementValue) : 1;
        counter.increment(increment);
    }

    public static class FormDataObject {
        public String incrementValue;
    }
}