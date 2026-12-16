package test.frontlet.pathvariables;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/products/{category}.html")
class PathVariablesPage {

    @ModelData("title")
    String getTitle() {
        return "Products Page";
    }
}
