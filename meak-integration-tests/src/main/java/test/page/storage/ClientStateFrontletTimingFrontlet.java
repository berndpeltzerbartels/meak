package test.page.storage;

import dev.meak.ClientState;
import dev.meak.Frontlet;
import dev.meak.ModelData;

@Frontlet
class ClientStateFrontletTimingFrontlet {

    @ModelData("frontletValue")
    int frontletValue(@ClientState("data") SessionStoragePageData data) {
        return data.getId();
    }
}
