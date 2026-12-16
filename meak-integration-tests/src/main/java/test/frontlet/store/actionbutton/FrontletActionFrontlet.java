package test.frontlet.store.actionbutton;

import dev.meak.Action;
import dev.meak.SessionStorage;
import dev.meak.Frontlet;


@Frontlet
class FrontletActionFrontlet {

    @Action("increment-from-frontlet")
    void incrementCounter(@SessionStorage("counter") Counter counter) {
        counter.increment(1);
    }
}