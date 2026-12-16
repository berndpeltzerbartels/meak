package test.page.router;

import dev.meak.Route;
import dev.meak.Router;
import dev.meak.WelcomePage;

@WelcomePage
@Router("/class-welcome-router")
class ClassWelcomeRouter {

    @Route("/start.html")
    String start() {
        return "/router-target/class.html?tab=start";
    }
}
