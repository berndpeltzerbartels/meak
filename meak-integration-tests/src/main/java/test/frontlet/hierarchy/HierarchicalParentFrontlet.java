package test.frontlet.hierarchy;

import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.ModelData;

@Frontlet
class HierarchicalParentFrontlet {

    @ModelData("projectId")
    String projectId(@FrontletParameter("projectId") String projectId) {
        return projectId;
    }

    @ModelData("view")
    String view(@FrontletParameter("view") String view) {
        return view;
    }
}
