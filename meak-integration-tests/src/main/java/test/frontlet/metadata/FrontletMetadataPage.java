package test.frontlet.metadata;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/frontlet-metadata-test.html")
class FrontletMetadataPage {

    @ModelData("title")
    String getTitle() {
        return "Frontlet Metadata Test Page";
    }
}
