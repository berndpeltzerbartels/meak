package test.page.security;

import dev.meak.auth.UserAccountImpl;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.*;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Disabled
public class ProtectedModelDataTest {

    @Nested
    @DisplayName("Protected model data is accessed without token and login form is displayed")
    class AccessDeniedNoUserTest {
        private IntegrationTestContext testContext;

        @BeforeEach
        void init() {
            testContext = IntegrationTestContext.builder()
                    .withSingleton(ProtectedModelDataPage1.class)
                    .withSingleton(ProtectedModelDataPage2.class)
                    .build();
        }

        @Test
        void test() {
            var client = testContext.openPage("/page1.html");
            var document = client.getDocument();
            var link = document.getElementById("link");

            link.click();

            assertThat(document.getElementByTagName("title").getInnerText()).isEqualTo("Login");
        }
    }

    @Nested
    @DisplayName("Protected model data is accessed with token and user is logged in, but roles do not match")
    class AccessDeniedWrongRoleTest {
        private IntegrationTestContext testContext;

        @BeforeEach
        void init() {
            var userAccount = new UserAccountImpl();
            userAccount.setUserId("user1");
            userAccount.setRoles(Set.of("simple-user"));


            testContext = IntegrationTestContext.builder()
                    .withSingleton(ProtectedModelDataPage1.class)
                    .withSingleton(ProtectedModelDataPage2.class)
                    .withLoggedInUser(userAccount, "passwd")
                    .build();
        }

        @Test
        void test() {
            var client = testContext.openPage("/page1.html");
            var document = client.getDocument();
            var link = document.getElementById("link");

            link.click();

            assertThat(document.getElementByTagName("title").getInnerText()).isEqualTo("Login");
        }
    }

    @Nested
    @DisplayName("Protected model data is accessed with token and user is logged in, roles match")
    class AccessGrantedTest {
        private IntegrationTestContext testContext;

        @BeforeEach
        void init() {
            var userAccount = new UserAccountImpl();
            userAccount.setUserId("user1");
            userAccount.setRoles(Set.of("simple-user", "admin"));

            testContext = IntegrationTestContext.builder()
                    .withSingleton(ProtectedModelDataPage1.class)
                    .withSingleton(ProtectedModelDataPage2.class)
                    .withLoggedInUser(userAccount, "passwd")
                    .build();
        }

        @Test
        void test() {
            var client = testContext.openPage("/page1.html");
            var document = client.getDocument();
            var link = document.getElementById("link");
            System.err.println(document.asString());
            assertThat(document.getElementByTagName("title").getInnerText()).isEqualTo("Page 1");


            link.click();

            assertThat(document.getElementByTagName("title").getInnerText()).isEqualTo("Login");
            assertThat(document.getElementById("redirectUri").getAttribute("value")).isNotEmpty();

            document.getInputElementById("username").setValue("user1");
            document.getInputElementById("password").setValue("passwd");
            document.getElementByTagName("button").click();

            assertThat(document.getElementByTagName("title").getInnerText()).isEqualTo("Page 2");


        }
    }


}
