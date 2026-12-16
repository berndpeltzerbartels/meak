package test.page.storage;

import dev.meak.ClientState;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.SharedValue;

@Page("/client-state-same-request.html")
class ClientStateSameRequestPage {

    @ModelData
    @SharedValue("stateInitialized")
    int initializeState(@ClientState("data") SessionStoragePageData data) {
        data.setId(44);
        data.setValue("initialized");
        return 1;
    }

    @ModelData("valueFromSameRequest")
    int valueFromSameRequest(@SharedValue("stateInitialized") int ignored,
                             @ClientState("data") SessionStoragePageData data) {
        return data.getId();
    }
}
