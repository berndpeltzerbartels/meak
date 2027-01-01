package test.frontlet;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.RefreshOnUpdateEvents;

@Page("/parameterRefreshPage.html")
@RefreshOnUpdateEvents("page-updated")
class ParameterRefreshPage {
    String district;

    @ModelData("target")
    String target() {
        return district == null ? "ParameterRefreshFrontlet" : "ParameterRefreshFrontlet?area=" + district;
    }
}
