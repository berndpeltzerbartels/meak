package test.page.modelcalls;

import lombok.RequiredArgsConstructor;
import dev.meak.Frontlet;
import dev.meak.ModelData;

@Frontlet
@RequiredArgsConstructor
class ModelCallFrontlet {
    private final ModelCallCounter counter;

    @ModelData("frontletCalls")
    int frontletCalls() {
        return counter.frontletModelCalls();
    }
}
