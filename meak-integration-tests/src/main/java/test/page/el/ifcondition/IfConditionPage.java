package test.page.el.ifcondition;


import dev.meak.ModelData;
import dev.meak.Page;

@Page("/ifCondition.html")
class IfConditionPage {

    @ModelData
    String data() {
        return "data";
    }

    @ModelData
    boolean canUndo() {
        return false;
    }
}
