package test.page.router;

import dev.meak.Page;
import dev.meak.WelcomePage;

@Page("/invalid-welcome-method.html")
class InvalidWelcomeMethodPage {

    @WelcomePage
    String invalidWelcomeMethod() {
        return "/router-target/invalid.html";
    }
}
