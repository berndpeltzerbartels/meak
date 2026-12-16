package test.page.forms.validation;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;

@Page("/IncompatibleParameterPage.html")
class IncompatibleParameterPage {

    @FormData("test-object")
    IncompatibleParameterPageData data() {
        return new IncompatibleParameterPageData();
    }

    @Action("save")
    void action(@FormData("test-object") IncompatibleParameterPageData data) {
    }
}
