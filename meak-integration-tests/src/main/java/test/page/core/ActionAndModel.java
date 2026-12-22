package test.page.core;

import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.NullAllowed;
import dev.meak.Page;
import dev.meak.PageResponse;
import dev.meak.QueryParameter;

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

    @ModelData("companyId")
    Long companyId(@QueryParameter("id") @NullAllowed Long id) {
        return id;
    }

    @Action("select")
    PageResponse select(@ActionParameter("companyId") long previous, @ActionParameter("target") long target) {
        return new PageResponse(ActionAndModel.class).queryParameter("id", target);
    }

    @Action("override")
    @ModelData("companyId")
    long override(@ActionParameter("companyId") long previous) {
        return previous + 1;
    }

    @Action("clear")
    @ModelData("companyId")
    Long clear(@ActionParameter("companyId") long previous) {
        return null;
    }

    @Action("refresh")
    void refresh(@QueryParameter("id") @NullAllowed Long id) {
    }

    @ModelData("queryParams")
    String businessValue() {
        return "business value";
    }
}
