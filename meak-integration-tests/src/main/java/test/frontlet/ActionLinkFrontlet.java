package test.frontlet;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.Frontlet;
import test.page.core.IndexPage;

/*

 */
@Frontlet
@RequiredArgsConstructor
class ActionLinkFrontlet {

    private final ActionLinkFrontletService service;

    @ModelData("data")
    ActionLinkFrontletData data() {
        return service.getData();
    }

    @ModelData("action3")
    String getAction3() {
        return "test-action3";
    }

    @ModelData("param")
    String currentValue() {
        return "from model";
    }

    @Action("test-action1")
    void action1(@ActionParameter("param") String value) {
        service.action(value);
    }

    @Action("test-action2")
    Class<?> action2(@ActionParameter("id") Integer id, @ActionParameter("value") String value) {
        service.action(new Object[]{id, value});
        return ActionLinkFrontlet.class;
    }

    @Action("test-action3")
    Class<?> action3() {
        return IndexPage.class;
    }


    @Action("test-action4")
    Class<?> action4(@ActionParameter("greeting") String greeting) {
        return SimpleFrontlet.class;
    }


}

