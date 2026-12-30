package test.page.forms.checkbox;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;

@Page("/record-checkbox.html")
class RecordCheckboxPage {
    record Options(boolean enabled) {}

    @FormData("options")
    Options options() {
        return new Options(true);
    }

    @Action("save")
    @FormData("options")
    Options save(@FormData("options") Options options) {
        return options;
    }
}
