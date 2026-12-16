package test.frontlet.instances;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;

import java.util.List;

@Page("/repeated-frontlet-instance-page.html")
class RepeatedFrontletInstancePage {

    @ModelData
    List<Integer> items() {
        return List.of(1, 2);
    }

    @Action(value = "refreshItems", updateEventKeys = "item-updated")
    void refreshItems() {
    }
}
