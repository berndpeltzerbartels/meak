package test.page.security;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.Roles;

@Page("/mixed.html")
class MixedPage {


    @Roles("user")
    @ModelData("userOnlyPage")
    public String userOnlyPage() {
        return "This page is accessible only to users with the 'user' role.";
    }
}