package test.frontlet.parameters;

import dev.meak.Action;
import dev.meak.Frontlet;
import dev.meak.FrontletResponse;

@Frontlet
public class FirstFrontlet {

    @Action("switchFrontlet")
    public FrontletResponse switchFrontlet() {
        return new FrontletResponse(SecondFrontlet.class)
                .frontletParameter("actionParam", "actionValue");
    }
}
