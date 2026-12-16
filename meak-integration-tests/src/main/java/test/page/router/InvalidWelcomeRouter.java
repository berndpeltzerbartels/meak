package test.page.router;

import dev.meak.Route;
import dev.meak.Router;
import dev.meak.WelcomePage;

@WelcomePage
@Router("/invalid-welcome-router")
class InvalidWelcomeRouter {

    @Route("/first.html")
    String first() {
        return "/router-target/first.html";
    }

    @Route("/second.html")
    String second() {
        return "/router-target/second.html";
    }
}
