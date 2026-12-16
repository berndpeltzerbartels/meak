package test.page.router;

import dev.meak.Page;
import dev.meak.Route;

@Page("/invalid-route-page.html")
class InvalidRoutePage {

    @Route
    String invalidRoute() {
        return "/router-target/1.html";
    }
}
