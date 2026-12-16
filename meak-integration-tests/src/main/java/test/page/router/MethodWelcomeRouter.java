package test.page.router;

import dev.meak.Route;
import dev.meak.Router;
import dev.meak.WelcomePage;

@Router("/welcome-router")
class MethodWelcomeRouter {

    @WelcomePage
    @Route("/start.html")
    String start() {
        return "/router-target/welcome.html?tab=start";
    }
}
