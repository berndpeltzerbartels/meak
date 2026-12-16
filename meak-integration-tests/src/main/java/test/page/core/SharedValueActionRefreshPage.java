package test.page.core;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.SharedValue;

@Page("/shared-value-action-refresh.html")
@RequiredArgsConstructor
class SharedValueActionRefreshPage {

    private final SharedValueActionRefreshService service;

    @SharedValue("value")
    String sharedValue() {
        return service.value();
    }

    @ModelData("value")
    String value(@SharedValue("value") String value) {
        return value;
    }

    @Action
    void update() {
        service.update("updated");
    }
}
