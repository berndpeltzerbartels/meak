package test.page.modelcalls;

import dev.meak.Frontlet;
import dev.meak.ModelData;
import dev.meak.ModelDataLoad;
import dev.meak.SharedValue;

@Frontlet
class EmbeddedInitialSharedValueNestedFrontlet {
    private int rootCalls;
    private int initialSelectionCalls;
    private int titleCalls;

    @SharedValue("nestedRoot")
    String root() {
        rootCalls++;
        return "nested-root";
    }

    @ModelData(varName = "nestedSelected", load = ModelDataLoad.INITIAL)
    @SharedValue("nestedSelected")
    String selected(@SharedValue("nestedRoot") String root) {
        initialSelectionCalls++;
        return root + "-selected";
    }

    @ModelData
    String nestedTitle(@SharedValue("nestedSelected") String selected) {
        titleCalls++;
        return "title-" + selected;
    }

    int getRootCalls() {
        return rootCalls;
    }

    int getInitialSelectionCalls() {
        return initialSelectionCalls;
    }

    int getTitleCalls() {
        return titleCalls;
    }
}
