package test.frontlet.scope;

import dev.meak.Action;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.FrontletResponse;
import dev.meak.ModelData;

@Frontlet
class CatalogFrontlet {
    private int quantity;

    @ModelData("category")
    String category(@FrontletParameter("category") String category) {
        return category;
    }

    @ModelData("quantity")
    int quantity() {
        return quantity;
    }

    @Action
    void add() {
        quantity++;
    }

    @Action
    FrontletResponse select() {
        return new FrontletResponse(CatalogFrontlet.class).frontletParameter("category", "Games");
    }
}
