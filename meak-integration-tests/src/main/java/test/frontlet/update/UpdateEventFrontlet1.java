package test.frontlet.update;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Frontlet;

@Frontlet
class UpdateEventFrontlet1 {

    private int loadCounter = 0;

    @ModelData("loadCount")
    int getLoadCount() {
        return ++loadCounter;
    }

    @Action(value = "triggerFrontlet2Update", updateEventKeys = {"frontlet2-update"})
    void triggerUpdate() {
        // Action that emits update event for Frontlet2
    }
}
