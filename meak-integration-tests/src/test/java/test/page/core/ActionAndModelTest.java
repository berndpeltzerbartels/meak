package test.page.core;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ActionAndModelTest {

    private IntegrationTestContext testContext;

    @BeforeEach
    void init() {
        testContext = IntegrationTestContext.builder()
                .withSingleton(ActionAndModel.class)
                .build();
    }

    @Test
    @DisplayName("In case a methode has @Action and @ModelData, the model data is provided to the page after the action is executed.")
    void testModelAction() {
        var client = testContext.openPage("/actionAndModel.html");
        client.getDocument().getElementById("action-link").click();
        // Retrieve the value provided as model data. The key corresponds to the @ModelData annotation.
        String modelData = client.getDocument().getElementById("result").getInnerText();
        assertThat(modelData).isEqualTo("Processed: input");
    }

    @Test
    void refreshedModelBeatsSubmittedParameterEvenWhenTheNewIdIsZero() {
        var client = testContext.openPage("/actionAndModel.html?id=0");
        client.getDocument().getElementById("select").click();
        assertThat(client.getDocument().getElementById("company").getInnerText()).isEqualTo("42");
        client.getDocument().getElementById("zero").click();
        assertThat(client.getDocument().getElementById("company").getInnerText()).isEqualTo("0");
    }

    @Test
    void namedParameterWithoutModelProviderIsNotPublished() {
        var client = testContext.openPage("/actionAndModel.html?id=7");
        client.getDocument().getElementById("select").click();
        assertThat(client.getDocument().getElementById("target").getInnerText()).isEmpty();
    }

    @Test
    void explicitActionResultBeatsBothSubmittedParameterAndModelProvider() {
        var client = testContext.openPage("/actionAndModel.html?id=3");
        client.getDocument().getElementById("override").click();
        assertThat(client.getDocument().getElementById("company").getInnerText()).isEqualTo("8");
    }

    @Test
    void explicitNullClearsTheValueRatherThanRestoringTheParameterOrModel() {
        var client = testContext.openPage("/actionAndModel.html?id=3");
        client.getDocument().getElementById("clear").click();
        assertThat(client.getDocument().getElementById("company").getInnerText()).isEmpty();
    }

    @Test
    void optionalQueryParameterCanBeAbsentWhenRefreshingTheSamePage() {
        var client = testContext.openPage("/actionAndModel.html");
        client.getDocument().getElementById("refresh").click();
        assertThat(client.getDocument().getElementById("company").getInnerText()).isEmpty();
    }

    @Test
    void frameworkContextDoesNotOverwriteSameNamedApplicationData() {
        var client = testContext.openPage("/actionAndModel.html?id=7");
        assertThat(client.getDocument().getElementById("context-id").getInnerText()).isEqualTo("7");
        assertThat(client.getDocument().getElementById("model-query").getInnerText()).isEqualTo("business value");
        client.getDocument().getElementById("select").click();
        assertThat(client.getDocument().getElementById("context-id").getInnerText()).isEqualTo("42");
        assertThat(client.getDocument().getElementById("model-query").getInnerText()).isEqualTo("business value");
    }
}
