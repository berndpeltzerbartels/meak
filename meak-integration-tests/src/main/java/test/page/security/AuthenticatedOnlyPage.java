package test.page.security;

import dev.meak.Action;
import dev.meak.Authenticated;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/authenticated-only.html")
@Authenticated
public class AuthenticatedOnlyPage {

    @ModelData
    String pageData() {
        return "Authenticated page accessible";
    }

    @Action
    void authenticatedAction() {
        // The controller already requires an authenticated user.
    }
}
