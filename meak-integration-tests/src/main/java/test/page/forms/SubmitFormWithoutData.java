package test.page.forms;

import lombok.Getter;
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;

@Getter
@Page("/submitFormWithoutData.html")
public class SubmitFormWithoutData {
    
    private boolean invoked = false;
    private SimpleObject submittedObject;

    @Action("save")
    void save(@FormData("formObject") SimpleObject simpleObject) {
        invoked = true;
        submittedObject = simpleObject;
    }

    void reset() {
        invoked = false;
        submittedObject = null;
    }
}
