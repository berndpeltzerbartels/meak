package test.page.modelcalls.actionstorageinvocation;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ClientState;
import dev.meak.Frontlet;
import dev.meak.FrontletResponse;
import dev.meak.ModelData;
import dev.meak.SharedValue;

@Frontlet
@RequiredArgsConstructor
class ActionStorageInvocationFrontlet {
    private final ActionStorageInvocationCounter counter;

    @SharedValue("actionStorageToken")
    String token() {
        counter.add("source.shared");
        return "source-token";
    }

    @ModelData("sourceModel")
    String model(@SharedValue("actionStorageToken") String token) {
        counter.add("source.model:" + token);
        return "model";
    }

    @ClientState("sourceState")
    String state(@SharedValue("actionStorageToken") String token) {
        counter.add("source.state:" + token);
        return "state";
    }

    @ModelData("sourceModelAndState")
    @ClientState("sourceModelAndState")
    String modelAndState(@SharedValue("actionStorageToken") String token) {
        counter.add("source.modelAndState:" + token);
        return "model-and-state";
    }

    record Order(long id, int[] quantities) {}

    @Action("submitOrder")
    void submitOrder(@ActionParameter("payload") Order order) {
        counter.add("order:" + order.id() + ":" + java.util.Arrays.toString(order.quantities()));
    }

    @Action("voidAction")
    void voidAction(@SharedValue("actionStorageToken") String token) {
        counter.add("source.voidAction:" + token);
    }

    @Action("sameFrontlet")
    FrontletResponse sameFrontlet(@SharedValue("actionStorageToken") String token) {
        counter.add("source.sameFrontlet:" + token);
        return new FrontletResponse(ActionStorageInvocationFrontlet.class).targetContainer("frontlet");
    }

    @Action("otherFrontlet")
    FrontletResponse otherFrontlet(@SharedValue("actionStorageToken") String token) {
        counter.add("source.otherFrontlet:" + token);
        return new FrontletResponse(ActionStorageInvocationTargetFrontlet.class).targetContainer("frontlet");
    }
}
