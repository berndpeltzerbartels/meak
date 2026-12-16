package test.page.storage;

import dev.meak.ClientState;
import dev.meak.LocalStorage;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.SessionStorage;

@Page("/response-store-data-target.html")
class ResponseStoreDataTargetPage {

    @ModelData
    String localValue(@LocalStorage(ResponseStoreDataSourcePage.LOCAL_KEY) String value) {
        return value;
    }

    @ModelData
    String sessionValue(@SessionStorage(ResponseStoreDataSourcePage.SESSION_KEY) String value) {
        return value;
    }

    @ModelData
    String clientValue(@ClientState(ResponseStoreDataSourcePage.CLIENT_KEY) String value) {
        return value;
    }
}
