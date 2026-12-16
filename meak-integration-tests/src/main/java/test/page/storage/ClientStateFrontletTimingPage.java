package test.page.storage;

import dev.meak.ClientState;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/client-state-frontlet-timing.html")
class ClientStateFrontletTimingPage {

    @ModelData
    int initializeState(@ClientState("data") SessionStoragePageData data) {
        data.setId(76);
        data.setValue("page");
        return 1;
    }
}
