package test.page.modelcalls;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Frontlet;

@Frontlet
class ActionFormDataLifecycleFrontlet {
    private int initialCalls;
    private int actionCalls;

    @FormData("step")
    FormDataLifecycleForm initialStep() {
        initialCalls++;
        return new FormDataLifecycleForm("frontlet-initial-step-" + initialCalls);
    }

    @Action
    @FormData("step")
    FormDataLifecycleForm selectStep() {
        actionCalls++;
        return new FormDataLifecycleForm("frontlet-selected-step-" + actionCalls);
    }

    int getInitialCalls() {
        return initialCalls;
    }

    int getActionCalls() {
        return actionCalls;
    }
}
