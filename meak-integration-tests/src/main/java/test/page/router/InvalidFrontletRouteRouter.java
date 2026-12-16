package test.page.router;

import dev.meak.FrontletResponse;
import dev.meak.Route;
import dev.meak.Router;

@Router("/invalid-frontlet-route")
class InvalidFrontletRouteRouter {

    @Route("/frontlet.html")
    FrontletResponse frontlet() {
        return new FrontletResponse("frontlet");
    }
}
