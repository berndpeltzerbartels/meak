package test.page.forms.checkbox;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;

@Page("/checkBox.html")
@RequiredArgsConstructor
class CheckBoxPage {

    private final CheckBoxFormService checkBoxFormService;

    @FormData("formData")
    public CheckBoxFormModel formData() {
        return checkBoxFormService.getCheckBoxFormModel();
    }

    @Action
    public void submit(@FormData("formData") CheckBoxFormModel formData) {
        checkBoxFormService.saveCheckBoxFormModel(formData);
    }
}