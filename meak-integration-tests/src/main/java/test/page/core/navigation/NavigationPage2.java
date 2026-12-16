package test.page.core.navigation;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;
import dev.meak.QueryParameter;

@Page("/{a}/page2.html")
class NavigationPage2 {
    private String pathVariable;
    private String parameter;

    @ModelData("pathVariable")
    String getPathVariable(@PathVariable("a") String pathVariable) {
        return pathVariable;
    }

    @ModelData("queryParameter")
    String getQueryParameter(@QueryParameter("param") String parameter) {
        return parameter;
    }
}
