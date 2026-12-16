package test.page.security;

import dev.meak.Page;
import dev.meak.Roles;

@Page("/admin.html")
@Roles("admin")
class AdminPage {
}
