package test.page.router;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;
import dev.meak.QueryParameter;

@Page("/router-target/{id}.html")
class RouterTargetPage {

    @ModelData
    String targetId(@PathVariable("id") String id) {
        return id;
    }

    @ModelData
    String targetTab(@QueryParameter("tab") String tab) {
        return tab;
    }
}
