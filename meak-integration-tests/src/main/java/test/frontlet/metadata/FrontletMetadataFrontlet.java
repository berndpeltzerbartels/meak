package test.frontlet.metadata;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Title;
import dev.meak.Frontlet;

@Frontlet
class FrontletMetadataFrontlet {

    @Title
    String getTitle() {
        return "Custom Frontlet Title";
    }

    @ModelData("message")
    String getMessage() {
        return "Frontlet with metadata";
    }

    @Action
    Class<?> loadSecondFrontlet() {
        return SecondFrontlet.class;
    }

    @Action
    Class<?> loadDeepLinkFrontlet() {
        return DeepLinkFrontlet.class;
    }
}
