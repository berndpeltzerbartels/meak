package test.frontlet.scope;

import dev.meak.context.IntegrationTestContext;
import dev.meak.context.TestRefreshEventPublisher;
import dev.meak.test.dom.Document;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FrontletModelScopeTest {
    private final IntegrationTestContext context = IntegrationTestContext.builder()
            .withSingleton(CatalogPage.class)
            .withSingleton(CatalogFrontlet.class)
            .withSingleton(CatalogSummary.class)
            .withSingleton(TestRefreshEventPublisher.class)
            .build();
    private final Document document = context.openPage(CatalogPage.class).getDocument();

    @Test
    void templateParametersFollowPageActionsWhileDefaultIsActive() {
        assertText("selection", "Books");
        click("change-default");
        assertText("selection", "Music");
    }

    @Test
    void pageActionCannotRestoreDefaultParametersAfterExplicitNavigation() {
        click("select");
        assertText("selection", "Games");
        click("change-default");
        publish("catalog-updated");
        assertText("selection", "Games");
        assertText("default", "Music");
    }

    @Test
    void frontletActionKeepsAccessToPageValuesImmediately() {
        click("add");
        assertText("quantity", "1");
        assertText("default", "Books");
        assertText("summary", "Books/Books/1");
    }

    @Test
    void pageActionReusesLatestFrontletModel() {
        click("select");
        click("add");
        click("change-default");
        assertText("quantity", "1");
        assertText("selection", "Games");
        assertText("summary", "Music/Games/1");
    }

    @Test
    void nestedActionPreservesBothLevelsOfParentData() {
        assertText("summary", "Books/Books/0");
        click("refresh-summary");
        assertText("summary", "Books/Books/0");
    }

    @Test
    void nestedEventUsesTheImmediateParentModel() {
        assertText("summary", "Books/Books/0");
        publish("summary-updated");
        assertText("summary", "Books/Books/0");
    }

    private void publish(String key) {
        context.getSingleton(TestRefreshEventPublisher.class).publishToAll(key);
    }

    private void click(String id) {
        document.getElementById(id).click();
    }

    private void assertText(String id, String expected) {
        assertThat(document.getElementById(id).getInnerText()).as(id).isEqualTo(expected);
    }
}
