package test.page.forms;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/simpleRecordForm/new.html")
class SimpleRecordForm {

    private SimpleRecord savedRecord;

    @FormData("recordForm")
    SimpleRecord recordForm() {
        return new SimpleRecord(null, "New User", "John", "Doe");
    }

    @Action("save")
    void save(@FormData("recordForm") SimpleRecord recordForm) {
        this.savedRecord = recordForm;
    }

    @ModelData("savedRecord")
    SimpleRecord savedRecord() {
        return savedRecord;
    }
}
