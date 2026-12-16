package test.frontlet.hierarchy;

import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.ModelData;

@Frontlet
class HierarchicalChildFrontlet {

    @ModelData("projectId")
    String projectId(@FrontletParameter("projectId") String projectId) {
        return projectId;
    }

    @ModelData("stepId")
    String stepId(@FrontletParameter("stepId") String stepId) {
        return stepId;
    }

    @ModelData("view")
    String view(@FrontletParameter("view") String view) {
        return view;
    }
}
