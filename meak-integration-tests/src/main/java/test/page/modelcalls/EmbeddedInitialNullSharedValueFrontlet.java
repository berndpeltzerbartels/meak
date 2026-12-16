package test.page.modelcalls;

import dev.meak.Frontlet;
import dev.meak.ModelData;
import dev.meak.ModelDataLoad;
import dev.meak.NullAllowed;
import dev.meak.SharedValue;

@Frontlet
class EmbeddedInitialNullSharedValueFrontlet {
    private int initialSelectionCalls;
    private int titleCalls;

    @ModelData(varName = "nullSelected", load = ModelDataLoad.INITIAL)
    @SharedValue("nullSelected")
    Object selected() {
        initialSelectionCalls++;
        return null;
    }

    @ModelData
    String nullTitle(@SharedValue("nullSelected") @NullAllowed Object selected) {
        titleCalls++;
        return selected == null ? "new" : "edit";
    }

    int getInitialSelectionCalls() {
        return initialSelectionCalls;
    }

    int getTitleCalls() {
        return titleCalls;
    }
}
