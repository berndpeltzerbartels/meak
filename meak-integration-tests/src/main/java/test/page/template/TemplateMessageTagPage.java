package test.page.template;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.validation.Mandatory;

@Page("/template-message-tag.html")
class TemplateMessageTagPage {

    @FormData("formData")
    FormModel formData() {
        return new FormModel();
    }

    @Action("save")
    void save(@FormData("formData") FormModel formData) {
    }

    static class FormModel {
        @Mandatory
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
