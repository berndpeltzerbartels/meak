package test.page.storage;

import dev.meak.Action;
import dev.meak.LocalStorage;
import dev.meak.Page;

@Page("/button-action-localStorage.html")
class ButtonActionLocalStoragePage {

    @LocalStorage("counter")
    int counter() {
        return 0;
    }

    @Action("increment-standalone")
    @LocalStorage("counter")
    int increment(@LocalStorage("counter") int current) {
        return current + 1;
    }

    @Action("decrement-standalone")
    @LocalStorage("counter")
    int decrement(@LocalStorage("counter") int current) {
        return current - 1;
    }
}
