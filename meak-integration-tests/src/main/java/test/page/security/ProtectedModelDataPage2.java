package test.page.security;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.Roles;

@Page("/page2.html")
public class ProtectedModelDataPage2 {

    @Roles("admin")
    @ModelData("adminData")
    String value2() {
        return "xyz";
    }
}
