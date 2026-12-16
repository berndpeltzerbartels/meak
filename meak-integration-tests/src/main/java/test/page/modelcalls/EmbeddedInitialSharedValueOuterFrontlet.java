package test.page.modelcalls;

import dev.meak.Frontlet;
import dev.meak.ModelData;

@Frontlet
class EmbeddedInitialSharedValueOuterFrontlet {

    @ModelData
    String innerFrontlet() {
        return "EmbeddedInitialSharedValueNestedFrontlet";
    }
}
