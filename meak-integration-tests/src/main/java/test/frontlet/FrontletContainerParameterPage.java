package test.frontlet;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/frontletContainerParameterPage.html")
class FrontletContainerParameterPage {

    @ModelData("categoryValue")
    String categoryValue() {
        return "electronics";
    }

    @ModelData("sortValue")
    String sortValue() {
        return "price";
    }
}
