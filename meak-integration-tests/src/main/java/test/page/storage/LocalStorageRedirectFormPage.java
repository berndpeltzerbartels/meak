package test.page.storage;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.PageUrlResponse;

@Page("/local-storage-redirect-form.html")
class LocalStorageRedirectFormPage {

    @FormData("start")
    LocalStorageRedirectFormData start() {
        return new LocalStorageRedirectFormData("", "");
    }

    @Action("enter")
    PageUrlResponse enter(@FormData("start") LocalStorageRedirectFormData formData) {
        return new PageUrlResponse("/local-storage-redirect-target.html")
                .localStorage("start", formData);
    }
}
