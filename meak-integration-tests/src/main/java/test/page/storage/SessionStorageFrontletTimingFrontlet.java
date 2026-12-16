package test.page.storage;

import dev.meak.Frontlet;
import dev.meak.ModelData;
import dev.meak.SessionStorage;

@Frontlet
class SessionStorageFrontletTimingFrontlet {

    @ModelData("frontletValue")
    int frontletValue(@SessionStorage("data") SessionStoragePageData data) {
        return data.getId();
    }
}
