package test.frontlet.metadata;

import dev.meak.ModelData;
import dev.meak.Frontlet;

@Frontlet(id = "SecondFrontlet", url = "/second-url", title = "Second Frontlet Title")
class SecondFrontlet {

    @ModelData("message")
    String getMessage() {
        return "Second frontlet loaded";
    }
}
