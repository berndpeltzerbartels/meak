package test.page.storage;

import dev.meak.Action;
import dev.meak.Page;
import dev.meak.SessionStorage;

@Page("/button-test.html")
class SessionStorageButtonActionTestPage {

    @SessionStorage("counterValue")
    int counterValue() {
        return 0;
    }

    @Action("increment-standalone")
    @SessionStorage("counterValue")
    int increment(@SessionStorage("counterValue") int current) {
        return current + 5;
    }

    @Action("decrement-standalone")
    @SessionStorage("counterValue")
    int decrement(@SessionStorage("counterValue") int current) {
        return current - 3;
    }
}
