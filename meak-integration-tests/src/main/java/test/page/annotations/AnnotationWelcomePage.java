package test.page.annotations;

import dev.meak.DefaultHtmlFile;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.UserId;
import dev.meak.WelcomePage;

@WelcomePage
@DefaultHtmlFile("AnnotationWelcomeTemplate")
@Page("/annotation-welcome.html")
class AnnotationWelcomePage {

    @ModelData("message")
    String message() {
        return "Welcome annotation resolved";
    }

    @ModelData("userId")
    String userId(@UserId String userId) {
        return userId;
    }
}
