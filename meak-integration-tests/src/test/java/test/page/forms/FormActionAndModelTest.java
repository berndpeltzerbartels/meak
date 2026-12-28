package test.page.forms;

import dev.meak.context.IntegrationTestContext;
import dev.meak.test.dom.OptionElement;
import dev.meak.test.dom.SelectElement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FormActionAndModelTest {

    private IntegrationTestContext context;

    @BeforeEach
    void init() {
        context = IntegrationTestContext.builder()
                .withSingleton(FormActionAndModel.class)
                .build();
    }

    @Test
    void selectingAnOptionSubmitsOnceAndRenderingDoesNotSubmit() {
        var doc = context.openPage("/formActionAndModel.html").getDocument();
        assertThat(doc.getElementById("other").getInnerText()).isEqualTo("Other model call 1");
        ((OptionElement) doc.getElementById("option-other")).select();
        assertThat(doc.getElementById("result").getInnerText()).isEqualTo("Processed: other");
        assertThat(doc.getElementById("other").getInnerText()).isEqualTo("Other model call 2");
    }

    @Test
    void changingTheSelectValueSubmitsOnce() {
        var doc = context.openPage("/formActionAndModel.html").getDocument();
        ((SelectElement) doc.getElementById("select-onchange")).setValue("other");
        assertThat(doc.getElementById("result").getInnerText()).isEqualTo("Processed: other");
        assertThat(doc.getElementById("other").getInnerText()).isEqualTo("Other model call 2");
    }

    @Test
    void testModelAction() {
        var client = context.openPage("/formActionAndModel.html");
        var inputElement = client.getDocument().getInputElementById("field1");
        inputElement.setValue("input");
        assertThat(client.getDocument().getElementById("result").getInnerText()).isEqualTo("Loaded from model method");
        assertThat(client.getDocument().getElementById("other").getInnerText()).isEqualTo("Other model call 1");

        client.getDocument().getElementById("save").click();

        String modelData = client.getDocument().getElementById("result").getInnerText();
        assertThat(modelData).isEqualTo("Processed: input");
        assertThat(client.getDocument().getElementById("other").getInnerText()).isEqualTo("Other model call 2");
    }

    @Test
    void nativeFormSubmitUsesDefaultActionButton() {
        var client = context.openPage("/formActionAndModel.html");
        var inputElement = client.getDocument().getInputElementById("field1");
        inputElement.setValue("input from submit");

        client.getDocument().querySelector("form").submit();

        String modelData = client.getDocument().getElementById("result").getInnerText();
        assertThat(modelData).isEqualTo("Processed: input from submit");
        assertThat(client.getDocument().getElementById("other").getInnerText()).isEqualTo("Other model call 2");
    }

    @Test
    void onchangeActionOnFormElementSubmitsConfiguredAction() {
        var client = context.openPage("/formActionAndModel.html");

        client.getDocument().getInputElementById("field-onchange-element").setValue("input from change");

        assertThat(client.getDocument().getElementById("result").getInnerText()).isEqualTo("Processed: input from change");
        assertThat(client.getDocument().getElementById("other").getInnerText()).isEqualTo("Other model call 2");
    }

    @Test
    void onchangeActionAttributeOnHtmlFormSubmitsConfiguredAction() {
        var client = context.openPage("/formActionAndModel.html");

        client.getDocument().getInputElementById("field-onchange-attribute").setValue("input from attribute");

        assertThat(client.getDocument().getElementById("result").getInnerText()).isEqualTo("Processed: input from attribute");
        assertThat(client.getDocument().getElementById("other").getInnerText()).isEqualTo("Other model call 2");
    }

    @Test
    void changeWithoutOnchangeActionDoesNotSubmit() {
        var client = context.openPage("/formActionAndModel.html");

        client.getDocument().getInputElementById("field1").setValue("typed only");

        assertThat(client.getDocument().getElementById("result").getInnerText()).isEqualTo("Loaded from model method");
        assertThat(client.getDocument().getElementById("other").getInnerText()).isEqualTo("Other model call 1");
    }
}
