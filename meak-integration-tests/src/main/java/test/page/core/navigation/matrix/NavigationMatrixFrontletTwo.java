package test.page.core.navigation.matrix;

import dev.meak.Frontlet;
import dev.meak.ModelData;

@Frontlet(containerId = "main")
class NavigationMatrixFrontletTwo {

    @ModelData
    String message() {
        return "from-class";
    }
}
