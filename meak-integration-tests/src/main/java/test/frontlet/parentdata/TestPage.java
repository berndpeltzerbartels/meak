package test.frontlet.parentdata;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/parentdata.html")
public class TestPage {
    @ModelData("parentValue")
    public String getParentValue() {
        return "parent123";
    }
}
