package test.frontlet.metadata;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/deep-linking-test.html")
class DeepLinkingPage {

    @ModelData("title")
    String getTitle() {
        return "Deep Linking Test Page";
    }
}
