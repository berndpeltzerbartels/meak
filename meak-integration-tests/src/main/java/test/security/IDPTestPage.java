package test.security;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.Roles;

@Page("/idp-test.html")
class IDPTestPage {

    @Roles("admin")
    @ModelData("localAuthentication")
    String model() {
        return "localAuthentication";
    }
}
