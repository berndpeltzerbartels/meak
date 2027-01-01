package test.frontlet.scope;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.RefreshOnUpdateEvents;

@Page("/catalog-scope.html")
@RefreshOnUpdateEvents("catalog-updated")
class CatalogPage {
    private String category = "Books";

    @ModelData("defaultCategory")
    String defaultCategory() {
        return category;
    }

    @Action
    void changeDefault() {
        category = "Music";
    }
}
