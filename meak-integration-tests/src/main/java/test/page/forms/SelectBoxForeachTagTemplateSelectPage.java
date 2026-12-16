package test.page.forms;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;

import java.util.List;

@Page("/selectBoxForeachTagTemplateSelect.html")
@RequiredArgsConstructor
class SelectBoxForeachTagTemplateSelectPage {

    private final SelectBoxFormService selectBoxFormService;

    @ModelData
    public List<SelectBoxFormOption> options() {
        return selectBoxFormService.options();
    }

    @FormData("formData")
    public SelectBoxFormModel formData() {
        return selectBoxFormService.getSelectBoxFormModel();
    }

    @Action
    public void submit(@FormData("formData") SelectBoxFormModel formData) {
        selectBoxFormService.saveSelectBoxFormModel(formData);
    }
}
