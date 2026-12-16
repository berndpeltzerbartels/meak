package test.page.storage;

import lombok.Getter;
import dev.meak.Action;
import dev.meak.Page;

@Getter
@Page("/button-action-localStorage.html")
public class ButtonActionLocalStoragePage {

    private int counter = 0;

    //@LocalStorage("counter")
    Integer counter() {
        return counter; // Startwert
    }

    @Action("increment-standalone")
        // @LocalStorage("counter")
    Integer incrementStandalone() {
        counter += 1;
        return counter;
    }

    @Action("decrement-standalone")
        //@LocalStorage("counter")
    Integer decrementStandalone() {
        counter -= 1;
        return counter;
    }
}