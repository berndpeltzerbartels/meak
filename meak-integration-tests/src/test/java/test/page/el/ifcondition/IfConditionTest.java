package test.page.el.ifcondition;

import dev.meak.context.IntegrationTestContext;
import dev.meak.test.dom.Element;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IfConditionTest {

    private IntegrationTestContext testContext;

    @BeforeEach
    void init() {
        testContext = IntegrationTestContext.builder()
                .withSingleton(IfConditionPage.class)
                .build();
    }

    @Test
    @DisplayName("Test aller Bedingungen auf IfConditionPage")
    void testConditions() {
        var client = testContext.openPage("/ifCondition.html");

        var body = client.getDocument().getElementByTagName("body");
        assertThat(body).isNotNull();

        // 1. <m:if condition="true">
        assertThat(body.getInnerText()).contains("Simple true");

        // 2. <m:if condition="notEmpty('123')">
        assertThat(body.getInnerText()).contains("True with function");

        // 3. <m:if condition="notEmpty(data)">
        assertThat(body.getInnerText()).contains("True with function and variable");

        // 4. <div id="condition-tag1" m:if="notEmpty(data)">
        Element tag1 = client.getDocument().getElementById("condition-tag1");
        assertThat(tag1).isNotNull();
        assertThat(tag1.getInnerText()).isEqualTo("True with function and variable in attribute style");

        // 5. <div id="condition-tag2" m:if="empty(data)"> - should not exist because data is not empty
        Element tag2 = client.getDocument().getElementById("condition-tag2");
        assertThat(tag2).isNull();

        // 6. <div id="condition-negated-boolean" m:if="${!canUndo}">
        Element negatedBoolean = client.getDocument().getElementById("condition-negated-boolean");
        assertThat(negatedBoolean).isNotNull();
        assertThat(negatedBoolean.getInnerText()).isEqualTo("True with negated boolean in attribute style");
    }
}
