package test.frontlet;

import dev.meak.Frontlet;
import dev.meak.ModelData;
import dev.meak.FrontletParameter;

@Frontlet
class SecondFrontletContainerParameterFrontlet {

    @ModelData("categoryId")
    String categoryId(@FrontletParameter("categoryId") String categoryId) {
        return categoryId;
    }
}
