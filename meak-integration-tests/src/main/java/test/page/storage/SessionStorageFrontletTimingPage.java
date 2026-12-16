package test.page.storage;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.SessionStorage;

@Page("/session-storage-frontlet-timing.html")
class SessionStorageFrontletTimingPage {

    @ModelData
    int initializeState(@SessionStorage("data") SessionStoragePageData data) {
        data.setId(74);
        data.setValue("page");
        return 1;
    }
}
