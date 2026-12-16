package test.frontlet;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Frontlet;

@Frontlet
class ActionLinkWithTargetFrontlet1 {

    @ModelData("target")
    String target() {
        return "container2";
    }

    @Action("test-action1")
    Class<?> action1() {
        return ActionLinkWithTargetFrontlet2.class;
    }
}
