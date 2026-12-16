package test.page.modelcalls;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/model-call-frontlet-page.html")
@RequiredArgsConstructor
class ModelCallFrontletPage {
    private final ModelCallCounter counter;

    @ModelData("pageCalls")
    int pageCalls() {
        return counter.pageModelCalls();
    }

    @Action("touch")
    void touch() {
        counter.pageActionCalled();
    }
}
