package test.page.storage;

import dev.meak.Frontlet;
import dev.meak.LocalStorage;
import dev.meak.ModelData;

@Frontlet
class LocalStorageFrontletTimingFrontlet {

    @ModelData("frontletValue")
    int frontletValue(@LocalStorage("data") SessionStoragePageData data) {
        return data.getId();
    }
}
