package test.page.el.expression;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExpressionLanguageTest {

    private IntegrationTestContext testContext;

    @BeforeEach
    void init() {
        testContext = IntegrationTestContext.builder()
                .withSingleton(ExpressionLanguagePage.class)
                .build();
    }

    @Test
    void evaluatesComputedBracketPropertyInTextAndAttributes() {
        var client = testContext.openPage("/expressionLanguage.html");

        assertThat(client.getDocument().getElementById("computed-key-text").getInnerText()).isEqualTo("First");
        assertThat(client.getDocument().getElementById("computed-key-attribute").getAttribute("data-label")).isEqualTo("First");
    }

    @Test
    void evaluatesDeferredSourceAttribute() {
        var client = testContext.openPage("/expressionLanguage.html");

        var image = client.getDocument().getElementById("deferred-src");
        assertThat(image.getAttribute("src")).isEqualTo("/assets/first.png");
        assertThat(image.hasAttribute("m:src")).isFalse();
    }

    @Test
    void evaluatesConditionsAndBuiltInFunctions() {
        var client = testContext.openPage("/expressionLanguage.html");

        assertThat(client.getDocument().getElementById("comparison-condition")).isNotNull();
        assertThat(client.getDocument().getElementById("attribute-if-expression")).isNotNull();
        assertThat(client.getDocument().getElementById("tag-if-result")).isNotNull();
        assertThat(client.getDocument().getElementById("tag-if-expression-result")).isNotNull();
        assertThat(client.getDocument().getElementById("default-value").getInnerText()).isEqualTo("fallback");
        assertThat(client.getDocument().getElementById("joined-items").getInnerText()).isEqualTo("alpha, beta, gamma");
    }

    @Test
    void evaluatesCustomElFunctionRegisteredInBrowserRuntime() {
        var client = testContext.openPage("/expressionLanguage.html");

        assertThat(client.getDocument().getElementById("custom-function").getInnerText()).isEqualTo("[First]");
    }

    @Test
    void evaluatesTagAndAttributeForeachSyntax() {
        var client = testContext.openPage("/expressionLanguage.html");
        var bodyText = client.getDocument().getElementByTagName("body").getInnerText();

        assertThat(bodyText).contains("alpha", "beta", "gamma");
        assertThat(client.getDocument().getElementById("tag-foreach").getInnerHTML())
                .contains("Keyboard", "Monitor", "data-id=\"p3\"");
        assertThat(client.getDocument().getElementById("tag-foreach-expression-array").getInnerHTML())
                .contains("0:Keyboard", "2:Monitor", "data-id=\"p3\"");
        assertThat(client.getDocument().getElementById("repeat-items").getInnerHTML())
                .contains("0:Keyboard", "2:Monitor", "data-id=\"p3\"");
    }
}
