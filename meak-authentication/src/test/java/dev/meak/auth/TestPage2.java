package dev.meak.auth;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.Roles;

@Page("/protected.html")
@Roles("admin")
class TestPage2 {
    @ModelData("message")
    String getMessage() {
        return "This should not be returned";
    }
}
