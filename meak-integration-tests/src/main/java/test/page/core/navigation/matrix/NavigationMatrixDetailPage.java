package test.page.core.navigation.matrix;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;
import dev.meak.QueryParameter;

@Page("/navigation/detail/{id}.html")
class NavigationMatrixDetailPage {

    @ModelData
    String detailId(@PathVariable("id") String id) {
        return id;
    }

    @ModelData
    String detailMode(@QueryParameter("mode") String mode) {
        return mode;
    }
}
