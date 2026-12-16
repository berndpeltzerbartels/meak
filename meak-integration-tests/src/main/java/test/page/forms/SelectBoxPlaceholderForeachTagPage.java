package test.page.forms;

import lombok.Data;
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;

import java.util.List;

@Page("/selectBoxPlaceholderForeachTag.html")
class SelectBoxPlaceholderForeachTagPage {

    @ModelData
    public List<SelectBoxFormOption> options() {
        return List.of(
                new SelectBoxFormOption("light", "Light"),
                new SelectBoxFormOption("dark", "Dark")
        );
    }

    @FormData("formData")
    public PlaceholderSelectFormModel formData() {
        return new PlaceholderSelectFormModel();
    }

    @Action
    public void submit(@FormData("formData") PlaceholderSelectFormModel formData) {
    }

    @Data
    public static class PlaceholderSelectFormModel {
        private String selectedValue = "";
    }
}
