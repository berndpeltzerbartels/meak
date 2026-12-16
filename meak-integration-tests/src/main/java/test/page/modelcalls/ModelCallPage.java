package test.page.modelcalls;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/model-call-page.html")
@RequiredArgsConstructor
class ModelCallPage {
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
