package test.page.storage;

import dev.meak.LocalStorage;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/local-storage-redirect-target.html")
class LocalStorageRedirectTargetPage {

    @ModelData("stored")
    LocalStorageRedirectFormData stored(@LocalStorage("start") LocalStorageRedirectFormData localStorage) {
        return localStorage;
    }
}
