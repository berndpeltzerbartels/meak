package test.frontlet;

import dev.meak.context.IntegrationTestContext;
import dev.meak.context.TestRefreshEventPublisher;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FrontletParameterRefreshTest {

    private final IntegrationTestContext context = IntegrationTestContext.builder()
            .withSingleton(ParameterRefreshPage.class)
            .withSingleton(ParameterRefreshFrontlet.class)
            .withSingleton(TestRefreshEventPublisher.class)
            .build();

    @Test
    void explicitParameterSurvivesFrontletAndParentRefresh() {
        var document = context.openPage(ParameterRefreshPage.class).getDocument();
        var events = context.getSingleton(TestRefreshEventPublisher.class);

        assertThat(document.getElementById("area").getInnerText()).isEqualTo("all");
        document.getElementById("select").click();
        assertThat(document.getElementById("area").getInnerText()).isEqualTo("Altona");

        events.publishToAll("area-updated");
        assertThat(document.getElementById("area").getInnerText()).isEqualTo("Altona");

        events.publishToAll("page-updated");
        assertThat(document.getElementById("area").getInnerText()).isEqualTo("Altona");
    }

    @Test
    void voidActionKeepsDynamicTemplateParameters() {
        var page = context.getSingleton(ParameterRefreshPage.class);
        page.district = "Mitte";
        var document = context.openPage(ParameterRefreshPage.class).getDocument();
        var events = context.getSingleton(TestRefreshEventPublisher.class);
        assertThat(document.getElementById("area").getInnerText()).isEqualTo("Mitte");

        page.district = "Nord";
        events.publishToAll("page-updated");
        assertThat(document.getElementById("area").getInnerText()).isEqualTo("Nord");

        document.getElementById("stay").click();
        page.district = "Bergedorf";
        events.publishToAll("page-updated");
        assertThat(document.getElementById("area").getInnerText()).isEqualTo("Bergedorf");
    }

    @Test
    void explicitNavigationToSameFrontletDetachesEvenWithoutNewParameters() {
        context.getSingleton(ParameterRefreshPage.class).district = "Mitte";
        var document = context.openPage(ParameterRefreshPage.class).getDocument();
        document.getElementById("reopen").click();
        context.getSingleton(ParameterRefreshPage.class).district = "Nord";
        context.getSingleton(TestRefreshEventPublisher.class).publishToAll("page-updated");
        assertThat(document.getElementById("area").getInnerText()).isEqualTo("Mitte");
    }

    @Test
    void parameterOnlyResponseOverridesTheTemplateOnRefresh() {
        context.getSingleton(ParameterRefreshPage.class).district = "Mitte";
        var document = context.openPage(ParameterRefreshPage.class).getDocument();
        document.getElementById("parameters").click();
        context.getSingleton(TestRefreshEventPublisher.class).publishToAll("page-updated");
        assertThat(document.getElementById("area").getInnerText()).isEqualTo("Nord");
    }
}
