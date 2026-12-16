package test.page.router;

import dev.meak.Route;
import dev.meak.Router;

@Router("/invalid-frontlet-class-route")
class InvalidFrontletClassRouteRouter {

    @Route("/frontlet.html")
    Class<?> frontletClass() {
        return RouterTargetFrontlet.class;
    }
}
