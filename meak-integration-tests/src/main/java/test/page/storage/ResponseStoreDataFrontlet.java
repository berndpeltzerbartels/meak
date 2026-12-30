package test.page.storage;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ClientState;
import dev.meak.Frontlet;
import dev.meak.LocalStorage;
import dev.meak.ModelData;
import dev.meak.SessionStorage;

@Frontlet(containerId = "target")
class ResponseStoreDataFrontlet {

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

    @FormData("draft")
    ClientStateFormData draft(@SessionStorage(ResponseStoreDataSourcePage.SESSION_KEY) String session,
                              @LocalStorage(ResponseStoreDataSourcePage.LOCAL_KEY) String local,
                              @ClientState(ResponseStoreDataSourcePage.CLIENT_KEY) String client) {
        return new ClientStateFormData(session + "/" + local + "/" + client);
    }

    @Action("saveDraft")
    @FormData("draft")
    ClientStateFormData save(@FormData("draft") ClientStateFormData draft,
                             @SessionStorage(ResponseStoreDataSourcePage.SESSION_KEY) String session,
                             @LocalStorage(ResponseStoreDataSourcePage.LOCAL_KEY) String local,
                             @ClientState(ResponseStoreDataSourcePage.CLIENT_KEY) String client) {
        return new ClientStateFormData(draft.text() + "/" + session + "/" + local + "/" + client);
    }
}
