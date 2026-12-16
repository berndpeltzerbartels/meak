package test.frontlet.update;

import dev.meak.ModelData;
import dev.meak.RefreshOnUpdateEvents;
import dev.meak.Frontlet;

@Frontlet
@RefreshOnUpdateEvents("frontlet2-update")
class UpdateEventFrontlet2 {

    private int loadCounter = 0;

    @ModelData("loadCount")
    int getLoadCount() {
        return ++loadCounter;
    }
}
