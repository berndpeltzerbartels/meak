package test.page.refresh;

import dev.meak.context.IntegrationTestContext;
import dev.meak.context.TestRefreshEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests refresh-event support in integration tests.
 * <p>
 * Two variants are demonstrated:
 * 1. simulatePushEvent() - directly from IntegrationTestContext
 * 2. TestRefreshEventPublisher injected into a service - the refresh event
 * arrives as a side-effect of calling the service method, exactly as
 * it would in production.
 */
class RefreshEventTest {

    private IntegrationTestContext context;

    @Test
    void pushPreservesEditedFieldsButReloadsUntouchedFields() {
        var client = context.openPage(MatchPage.class);
        var document = client.getDocument();
        document.getInputElementById("goals").setValue("3");
        context.getSingleton(MatchPage.class).team = "Away";
        context.simulatePushEvent("score-updated");
        context.simulatePushEvent("score-updated");
        assertThat(document.getInputElementById("goals").getValue()).isEqualTo("3");
        assertThat(document.getInputElementById("team").getValue()).isEqualTo("Away");
        client.openPage("/matchSummary.html");
        client.openPage("/matchPage.html");
        assertThat(client.getDocument().getInputElementById("goals").getValue()).isEqualTo("0");
    }

    @Test
    void frontletSubscriptionFollowsEachClientAcrossNavigationAndReturn() {
        var first = context.openPage(MatchPage.class);
        var second = context.openPage(MatchPage.class);
        var board = context.getSingleton(ScoreBoard.class);
        var events = context.getSingleton(TestRefreshEventPublisher.class);

        first.getDocument().getElementById("summary-link").click();
        board.setMinutes(12);
        events.publishToAll("minutes-updated");
        assertThat(first.getDocument().getElementById("minutes")).isNull();
        assertThat(second.getDocument().getElementById("minutes").getInnerText()).isEqualTo("12");

        first.openPage("/matchPage.html");
        assertThat(first.getDocument().getElementById("minutes").getInnerText()).isEqualTo("12");
        board.setMinutes(13);
        events.publishToClient("minutes-updated", first.getLocalStorage().getItem("meak.clientId"));
        assertThat(first.getDocument().getElementById("minutes").getInnerText()).isEqualTo("13");
        assertThat(second.getDocument().getElementById("minutes").getInnerText()).isEqualTo("12");

        board.setMinutes(14);
        events.publishToAll("minutes-updated");
        assertThat(first.getDocument().getElementById("minutes").getInnerText()).isEqualTo("14");
        assertThat(second.getDocument().getElementById("minutes").getInnerText()).isEqualTo("14");
    }

    @Test
    void returningViaLinksReactivatesTheCachedFrontletOnEveryVisit() {
        var client = context.openPage(MatchPage.class);
        var board = context.getSingleton(ScoreBoard.class);
        for (int minute = 1; minute <= 3; minute++) {
            client.getDocument().getElementById("summary-link").click();
            assertThat(client.getDocument().getElementById("minutes")).isNull();
            client.getDocument().getElementById("match-link").click();
            assertThat(client.getDocument().getElementById("minutes").getInnerText())
                    .isEqualTo(String.valueOf(minute - 1));
            board.setMinutes(minute);
            context.simulatePushEvent("minutes-updated");
            assertThat(client.getDocument().getElementById("minutes").getInnerText())
                    .isEqualTo(String.valueOf(minute));
        }
    }

    @Test
    void backgroundRefreshAndDirectClientNavigationShareOneJavascriptContext() throws Exception {
        var client = context.openPage(MatchPage.class);
        var publisher = context.getSingleton(TestRefreshEventPublisher.class);
        var start = new java.util.concurrent.CountDownLatch(1);
        var pool = java.util.concurrent.Executors.newSingleThreadExecutor();
        try {
            var updates = pool.submit(() -> {
                start.await();
                for (int i = 0; i < 10; i++) publisher.publishToAll("score-updated");
                return true;
            });
            start.countDown();
            for (int i = 0; i < 10; i++) client.openPage("/matchPage.html");
            assertThat(updates.get(20, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            assertThat(client.getDocument().getElementById("match-title").getInnerText())
                    .isEqualTo("Home FC vs. Away United");
        } finally {
            pool.shutdownNow();
        }
    }

    @BeforeEach
    void init() {
        context = IntegrationTestContext.builder()
                .withSingleton(MatchPage.class)
                .withSingleton(MatchSummaryPage.class)
                .withSingleton(ScoreBoard.class)
                // TestRefreshEventPublisher replaces the real RefreshEventPublisherImpl.
                // It is wired automatically by IntegrationTestContext with the JS mock.
                .withSingleton(TestRefreshEventPublisher.class)
                .withSingleton(MatchService.class)
                .build();
    }

    @Test
    void beforeOpeningAPageEventsHaveNoRecipientAndLaterEventsStillRefresh() {
        var service = context.getSingleton(MatchService.class);
        service.homeGoal();
        var doc = context.openPage(MatchPage.class).getDocument();
        assertThat(doc.getElementById("home-goals").getInnerText()).isEqualTo("1");
        service.homeGoal();
        assertThat(doc.getElementById("home-goals").getInnerText()).isEqualTo("2");
    }

    @Test
    @DisplayName("Test refresh publisher replaces the default framework publisher in integration tests")
    void testRefreshPublisherIsInjectedIntoTheService() throws Exception {
        var publisherField = MatchService.class.getDeclaredField("refreshEventPublisher");
        publisherField.setAccessible(true);
        var injectedPublisher = publisherField.get(context.getSingleton(MatchService.class));

        assertThat(injectedPublisher)
                .as("injected refresh publisher type")
                .isInstanceOf(TestRefreshEventPublisher.class);
    }

    @Test
    @DisplayName("simulatePushEvent() refreshes page that listens to the event key")
    void simulatePushEventRefreshesPage() {
        var client = context.openPage(MatchPage.class);

        assertThat(client.getDocument().getElementById("match-title").getInnerText())
                .isEqualTo("Home FC vs. Away United");

        // Simulate a server refresh event - MatchPage listens to "score-updated"
        var updated = context.simulatePushEvent("score-updated");

        assertThat(updated.getDocument().getElementById("match-title").getInnerText())
                .isEqualTo("Home FC vs. Away United");
    }

    @Test
    @DisplayName("simulatePushEvent() refreshes frontlet that listens to the event key")
    void simulatePushEventRefreshesFrontlet() {
        var client = context.openPage(MatchPage.class);

        assertThat(client.getDocument().getElementById("home-goals").getInnerText())
                .isEqualTo("0");

        assertThat(client.getDocument().getElementById("away-goals").getInnerText())
                .isEqualTo("0");

        // Directly manipulate the ScoreBoard state and trigger the refresh event.
        context.getSingleton(ScoreBoard.class).setScore(1, 0);
        context.simulatePushEvent("score-updated");

        assertThat(client.getDocument().getElementById("home-goals").getInnerText())
                .isEqualTo("1");

        assertThat(client.getDocument().getElementById("away-goals").getInnerText())
                .isEqualTo("0");
    }

    @Test
    @DisplayName("Refresh events update all open clients of the same context")
    void refreshEventsUpdateAllOpenClients() {
        var clientA = context.openPage(MatchPage.class);
        var clientB = context.openPage(MatchPage.class);

        var matchService = context.getSingleton(MatchService.class);
        matchService.homeGoal();

        assertThat(clientA.getDocument().getElementById("home-goals").getInnerText())
                .isEqualTo("1");

        assertThat(clientB.getDocument().getElementById("home-goals").getInnerText())
                .isEqualTo("1");
    }


    @Test
    @DisplayName("Multiple goals accumulate correctly via refresh events")
    void multipleGoalsAccumulateCorrectly() {
        var client = context.openPage(MatchPage.class);

        var matchService = context.getSingleton(MatchService.class);
        matchService.homeGoal();
        matchService.homeGoal();
        matchService.awayGoal();
        context.simulatePushEvent("score-updated");

        assertThat(client.getDocument().getElementById("home-goals").getInnerText())
                .isEqualTo("2");

        assertThat(client.getDocument().getElementById("away-goals").getInnerText())
                .isEqualTo("1");
    }

    @Test
    @DisplayName("Refresh event with wrong key does not refresh the frontlet")
    void wrongEventKeyDoesNotRefreshFrontlet() {
        var client = context.openPage(MatchPage.class);

        context.getSingleton(ScoreBoard.class).setScore(3, 2);

        // "other-event" is not in @RefreshOnUpdateEvents("score-updated")
        context.simulatePushEvent("other-event");

        // Score should still show 0:0 - frontlet was not refreshed
        assertThat(client.getDocument().getElementById("home-goals").getInnerText())
                .isEqualTo("0");

        assertThat(client.getDocument().getElementById("away-goals").getInnerText())
                .isEqualTo("0");
    }

    @Test
    @DisplayName("Refresh event fired by simulation method is received by the page")
    void refreshEventFiredBySimulationMethodIsReceivedByPage() {
        var client = context.openPage(MatchPage.class);

        var scoreBoard = context.getSingleton(ScoreBoard.class);
        scoreBoard.setMinutes(10);

        context.simulatePushEvent("minutes-updated");

        assertThat(client.getDocument().getElementById("minutes").getInnerText())
                .isEqualTo("10");

    }

    @Test
    @DisplayName("Refresh event does not refresh a frontlet from a previously displayed page")
    void refreshEventDoesNotRefreshDetachedFrontlet() {
        var client = context.openPage(MatchPage.class);

        assertThat(client.getDocument().getElementById("home-goals").getInnerText())
                .isEqualTo("0");

        client.getDocument().getElementById("summary-link").click();
        context.getSingleton(ScoreBoard.class).setScore(2, 0);
        context.simulatePushEvent("score-updated");

        assertThat(client.getDocument().getElementById("summary").getInnerText())
                .isEqualTo("Match summary");
        assertThat(client.getDocument().getElementById("home-goals"))
                .isNull();
    }


}
