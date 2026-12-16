package test.frontlet;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Frontlet;

@Frontlet
class ActionLinkWithTargetFrontlet2 {

    @ModelData("target")
    String target() {
        return "container1";
    }

    @Action("test-action2")
    Class<?> action1() {
        return ActionLinkWithTargetFrontlet3.class;
    }
}
