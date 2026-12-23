package test.page.storage;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.SessionStorage;

@Page("/session-storage-actions.html")
class SessionStoragePage {
    @SessionStorage("data")
    SessionStoragePageData data() {
        return new SessionStoragePageData(100, "initial");
    }

    @FormData("formData")
    SessionStoragePageData form() {
        return new SessionStoragePageData();
    }

    @Action("link-action")
    @SessionStorage("data")
    SessionStoragePageData linkAction(@SessionStorage("data") SessionStoragePageData data) {
        return new SessionStoragePageData(data.getId() + 100, "from link");
    }

    @Action("form-action")
    @SessionStorage("data")
    SessionStoragePageData formAction(@SessionStorage("data") SessionStoragePageData data,
                                      @FormData("formData") SessionStoragePageData form) {
        return new SessionStoragePageData(data.getId() + 100, form.getValue());
    }
}
