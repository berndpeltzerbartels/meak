package test.page.storage;

import dev.meak.LocalStorage;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.SharedValue;

@Page("/local-storage-same-request.html")
class LocalStorageSameRequestPage {

    @ModelData
    @SharedValue("stateInitialized")
    int initializeState(@LocalStorage("data") SessionStoragePageData data) {
        data.setId(43);
        data.setValue("initialized");
        return 1;
    }

    @ModelData("valueFromSameRequest")
    int valueFromSameRequest(@SharedValue("stateInitialized") int ignored,
                             @LocalStorage("data") SessionStoragePageData data) {
        return data.getId();
    }
}
