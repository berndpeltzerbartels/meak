package test.page.core;

import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/actionAndModel.html")
public class ActionAndModel {

    /**
     * An action method that processes the input and simultaneously provides the result
     * as model data using the @ModelData annotation.
     */
    @Action("test-action-model")
    @ModelData("modelActionData")
    public String modelAction(@ActionParameter("value") String value) {
        return "Processed: " + value;
    }
}
