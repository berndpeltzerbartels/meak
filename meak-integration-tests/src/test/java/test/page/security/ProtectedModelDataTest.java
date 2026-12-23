package test.page.security;

import dev.meak.auth.UserAccountImpl;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ProtectedModelDataTest {

    @Test
    void anonymousVisitorCannotLoadAdminData() {
        checkNavigation(null, false);
    }

    @Test
    void ordinaryUserCannotLoadAdminData() {
        checkNavigation(Set.of("simple-user"), false);
    }

    @Test
    void adminSeesProtectedDataWithoutAnotherLogin() {
        checkNavigation(Set.of("simple-user", "admin"), true);
    }

    private void checkNavigation(Set<String> roles, boolean allowed) {
        var builder = IntegrationTestContext.builder()
                .withSingleton(ProtectedModelDataPage1.class)
                .withSingleton(ProtectedModelDataPage2.class);
        if (roles != null) {
            var user = new UserAccountImpl();
            user.setUserId("user1");
            user.setRoles(roles);
            builder.withLoggedInUser(user, "passwd");
        }
        var context = builder.build();
        var client = context.openPage("/page1.html");
        client.getDocument().getElementById("link").click();

        var page = context.getSingleton(ProtectedModelDataPage2.class);
        if (allowed) {
            assertThat(page.invocations).isEqualTo(1);
            assertThat(client.getDocument().getElementById("report").getInnerText()).isEqualTo("Admin report");
        } else {
            assertThat(client.getWindow().location.href).contains("/login.html");
            assertThat(page.invocations).isZero();
            assertThat(client.getDocument().asString()).doesNotContain("Admin report");
        }
    }
}
