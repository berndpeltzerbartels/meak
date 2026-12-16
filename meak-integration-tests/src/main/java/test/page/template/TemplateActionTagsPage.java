package test.page.template;

import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/template-action-tags.html")
class TemplateActionTagsPage {

    private String actionResult = "none";
    private int buttonClicks;

    @ModelData("actionResult")
    String actionResult() {
        return actionResult;
    }

    @ModelData("buttonClicks")
    int buttonClicks() {
        return buttonClicks;
    }

    @Action("tag-action")
    void tagAction(@ActionParameter("value") String value) {
        actionResult = value;
    }

    @Action("button-action")
    void buttonAction() {
        buttonClicks++;
    }
}
