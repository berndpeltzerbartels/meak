package test.page.core;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/actionPage.html")
@RequiredArgsConstructor
class ActionLinkPage {

    private final ActionLinkPageService service;

    @ModelData("actionLinkData")
    ActionLinkPageData data() {
        return service.getData();
    }

    @ModelData("action3")
    String getAction3() {
        return "test-action3";
    }

    @ModelData("action5Id")
    int action5Id() {
        return 303;
    }

    @Action("test-action1")
    void action1(@ActionParameter("value") String value) {
        service.update(new ActionLinkPageData(123, value));
    }

    @Action("test-action2")
    Class<?> action2(@ActionParameter("id") int id, @ActionParameter("value") String value) {
        service.update(new ActionLinkPageData(id, value));
        return ActionLinkPage.class;
    }

    @Action("test-action3")
    Class<?> action3(@ActionParameter("id") int id, @ActionParameter("value3") String value) {
        service.update(new ActionLinkPageData(id, value));
        return IndexPage.class;
    }

    @Action("test-action4")
    void action4(@ActionParameter("id") int id, @ActionParameter("value") String value) {
        service.update(new ActionLinkPageData(id, value));
    }

    @Action("test-action5")
    void action5(@ActionParameter("id") int id, @ActionParameter("value") String value) {
        service.update(new ActionLinkPageData(id, value));
    }

}

