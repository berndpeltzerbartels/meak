package test.page.storage;

import dev.meak.LocalStorage;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/local-storage-frontlet-timing.html")
class LocalStorageFrontletTimingPage {

    @ModelData
    int initializeState(@LocalStorage("data") SessionStoragePageData data) {
        data.setId(75);
        data.setValue("page");
        return 1;
    }
}
