package test.page.core.navigation;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NavigationPageTest {

    private IntegrationTestContext testContext;

    @BeforeEach
    void init() {
        testContext = IntegrationTestContext.builder()
                .withSingleton(NavigationPage1.class)
                .withSingleton(NavigationPage2.class)
                .withSingleton(NavigationPage3.class)
                .build();
    }

    @Test
    void bodyAttributesFollowNavigationAndAreClearedOnAnUnstyledPage() {
        var document = testContext.openPage("/page1.html").getDocument();
        assertThat(document.getBody().getAttribute("class")).isEqualTo("overview");
        assertThat(document.getBody().getAttribute("data-list")).isEqualTo("all");

        document.getElementById("action-link3").click();
        assertThat(document.getBody().getAttribute("class")).isEqualTo("details");
        assertThat(document.getBody().getAttribute("data-record")).isEqualTo("xyz");
        assertThat(document.getBody().hasAttribute("data-list")).isFalse();

        document.getElementById("back-overview").click();
        assertThat(document.getBody().getAttribute("class")).isEqualTo("overview");
        assertThat(document.getBody().getAttribute("data-list")).isEqualTo("all");
        assertThat(document.getBody().hasAttribute("data-record")).isFalse();

        document.getElementById("action-link1").click();
        assertThat(document.getElementByTagName("title").getInnerText()).isEqualTo("Page 3");
        assertThat(document.getBody().hasAttribute("class")).isFalse();
        assertThat(document.getBody().hasAttribute("data-list")).isFalse();
    }

    @Test
    @DisplayName("Return value of the action is a page class.")
    void simpleNavigationAction() {
        var client = testContext.openPage("/page1.html");
        var document = client.getDocument();
        document.getElementById("action-link1").click();

        assertThat(document.getElementByTagName("title").getInnerText()).isEqualTo("Page 3");
    }


    @Test
    @DisplayName("Action is triggered by form submission  and return value is another page's class.")
    void formAction() {
        var client = testContext.openPage("/page1.html");
        var document = client.getDocument();
        document.getElementById("action-link2").click();

        assertThat(document.getElementByTagName("title").getInnerText()).isEqualTo("Page 3");
    }

    @Test
    @DisplayName("Return value of the action is a url with path-variable and parameter.")
    void urlAction() {
        var client = testContext.openPage("/page1.html");
        var document = client.getDocument();
        document.getElementById("action-link3").click();

        assertThat(document.getElementByTagName("title").getInnerText()).isEqualTo("Page 2");
        assertThat(document.getElementById("pathVariable").getInnerText()).isEqualTo("xyz");
        assertThat(document.getElementById("queryParameter").getInnerText()).isEqualTo("123");
    }

}
