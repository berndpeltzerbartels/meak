package test.frontlet.parameters;

import dev.meak.ModelData;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;

@Frontlet
public class SecondFrontlet {

    @ModelData
    public String combinedParams(
            @FrontletParameter("actionParam") String actionParam,
            @FrontletParameter("containerParam") String containerParam) {
        return "Action: " + actionParam + ", Container: " + containerParam;
    }

    @ModelData
    public String actionParam(@FrontletParameter("actionParam") String actionParam) {
        return actionParam;
    }

    @ModelData
    public String containerParam(@FrontletParameter("containerParam") String containerParam) {
        return containerParam;
    }
}
