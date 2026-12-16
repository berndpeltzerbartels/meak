package test.page.template;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/template-target.html")
class TemplateTargetPage {

    @ModelData("title")
    String title() {
        return "Template Target";
    }
}
