package test.frontlet.instances;

import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.Page;

import java.util.List;

@Page("/repeated-action-frontlet-instance-page.html")
class RepeatedActionFrontletInstancePage {

    @ModelData
    List<Integer> items() {
        return List.of(1, 2);
    }

    @Action(value = "refreshItems", updateEventKeys = "action-item-updated")
    void refreshItems() {
    }

    @Action
    void selectItem(@ActionParameter("itemId") Integer itemId) {
    }
}
