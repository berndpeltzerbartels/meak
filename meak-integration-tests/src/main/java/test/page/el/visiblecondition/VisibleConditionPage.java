package test.page.el.visiblecondition;

import lombok.RequiredArgsConstructor;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/visibleCondition.html")
@RequiredArgsConstructor
class VisibleConditionPage {

    private final VisibleConditionService service;

    @ModelData
    String data() {
        return service.getData();
    }
}
