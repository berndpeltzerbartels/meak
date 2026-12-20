package test.page.core;

import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.ModelData;

@Frontlet
public class MissingParameterFrontlet {
    @ModelData("value")
    public Long value(@FrontletParameter("id") Long id) {
        return id;
    }
}
