package test.page.core;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PageLinkTest {

    private IntegrationTestContext testContext;

    @BeforeEach
    void init() {
        testContext = IntegrationTestContext.builder()
                .withSingleton(PageLink1.class)
                .withSingleton(PageLink2.class)
                .build();
    }

    @Test
    @DisplayName("Click link to another page, then click the link back to first page")
    void test() {
        var controller1 = testContext.getSingleton(PageLink1.class);
        var controller2 = testContext.getSingleton(PageLink2.class);

        var client = testContext.openPage("/pageLink1.html"); // open link 1 first time
        assertThat(client.getDocument().getElementByTagName("title").getInnerText()).isEqualTo("PageLink1");
        assertThat(controller1.getInvocations()).isEqualTo(1);
        assertThat(client.getDocument().getElementById("link1").getInnerText()).isEqualTo("Link to PageLink2");

        client.getDocument().getElementById("link1").click(); // go to PageLink2.html
        assertThat(client.getDocument().getElementByTagName("title").getInnerText()).isEqualTo("PageLink2");
        assertThat(controller2.getInvocations()).isEqualTo(1);

        client.getDocument().getElementById("link2").click(); // go back to PageLink1.html
        assertThat(controller1.getInvocations()).isEqualTo(2);
    }

    @Test
    void historyCanRevisitAndReplaceAnEntryWithoutKeepingAnObsoleteBranch() {
        var client = testContext.openPage(PageLink1.class);
        var history = client.getWindow().getHistory();
        client.getDocument().getElementById("link1").click();
        var second = history.getCurrentId();
        assertThat(second).contains("pageLink2");
        assertThat(history.canGoBack()).isTrue();
        history.back();
        assertThat(history.canGoForward()).isTrue();
        history.forward();
        assertThat(history.getCurrentId()).isEqualTo(second);
        history.back();
        history.pushState(Map.of("page", 3), "Third");
        assertThat(history.canGoForward()).isFalse();
        history.replaceState(Map.of("page", 4), "Fourth", "/fourth.html");
        assertThat(history.getCurrentState()).containsEntry("page", 4);
        assertThat(history.getCurrentId()).isEqualTo("/fourth.html");
        history.reset();
        assertThat(history.getEntries()).isEmpty();
        assertThat(history.canGoBack()).isFalse();
    }

    @Test
    void contextStorageBelongsToTheFirstClientAndSurvivesNavigation() {
        var first = testContext.openPage(PageLink1.class);
        var other = testContext.openPage(PageLink2.class);
        assertThat(first.getAppContext()).isSameAs(other.getAppContext()).isSameAs(testContext.getAppContext());
        assertThat(first.getTestEnvironment()).isNotSameAs(other.getTestEnvironment());
        assertThat(first.getTestEnvironment().getDocument()).isSameAs(first.getDocument());
        var session = testContext.getSessionStorage();
        assertThat(session).isSameAs(first.getSessionStorage());
        session.setItem("draft", "{\"value\":\"Tea\"}");
        testContext.getLocalStorage().setItem("quantity", "{\"value\":3}");
        first.getDocument().getElementById("link1").click();
        assertThat(session.getStringValue("draft")).isEqualTo("Tea");
        assertThat(first.getLocalStorage().getAsMap()).containsEntry("quantity", 3);
        assertThat(other.getSessionStorage().getAsMap()).doesNotContainKey("draft");
        assertThat(other.getLocalStorage().getItem("quantity")).isNull();
        session.removeItem("draft");
        assertThat(session.getParsedValue("draft")).isNull();
    }
}
