package test.frontlet.samefrontletresponse;

import dev.meak.Action;
import dev.meak.Frontlet;
import dev.meak.FrontletResponse;
import dev.meak.ModelData;
import dev.meak.FrontletParameter;

@Frontlet
class SameFrontlet {
    static String lastStep;

    @ModelData
    String pipeline(@FrontletParameter("pipelineId") long pipelineId) {
        return String.valueOf(pipelineId);
    }

    @ModelData
    String step(@FrontletParameter("stepId") long stepId) {
        lastStep = String.valueOf(stepId);
        return String.valueOf(stepId);
    }

    @Action
    FrontletResponse selectStep() {
        return new FrontletResponse("SameFrontlet?pipelineId=1&stepId=2");
    }

    @Action
    FrontletResponse selectTaggedStep() {
        return new FrontletResponse("SameFrontlet?pipelineId=1&stepId=20");
    }
}
