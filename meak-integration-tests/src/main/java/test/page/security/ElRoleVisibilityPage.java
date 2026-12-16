package test.page.security;

import dev.meak.ModelData;
import dev.meak.Page;

import java.util.List;

@Page("/el-role-visibility.html")
class ElRoleVisibilityPage {

    @ModelData("visibleRoles")
    List<String> visibleRoles() {
        return List.of("SUPPORT", "ADMIN");
    }
}
