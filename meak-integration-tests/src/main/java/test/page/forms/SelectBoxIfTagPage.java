package test.page.forms;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/selectBoxIfTag.html")
class SelectBoxIfTagPage {

    @ModelData
    public boolean showOption() {
        return true;
    }
}
