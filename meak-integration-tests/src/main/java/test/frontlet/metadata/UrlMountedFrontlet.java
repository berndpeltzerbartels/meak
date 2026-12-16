package test.frontlet.metadata;

import dev.meak.Frontlet;
import dev.meak.ModelData;
import dev.meak.PathVariable;

@Frontlet(url = "/frontlet-url/{segment}.html", containerId = "url-mounted")
class UrlMountedFrontlet {

    @ModelData
    String segment(@PathVariable("segment") String segment) {
        return segment;
    }
}
