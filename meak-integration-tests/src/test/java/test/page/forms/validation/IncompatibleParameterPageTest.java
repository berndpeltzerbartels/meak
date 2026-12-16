package test.page.forms.validation;

import dev.meak.context.IntegrationTestContext;
import dev.meak.test.dom.Document;
import dev.meak.test.dom.Element;
import dev.meak.test.dom.ElementImpl;
import dev.meak.test.dom.InputElement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test for validation. The form contains two integer fields, one is mandatory, the other is not.
 */
@DisplayName("Validation test. The form contains two integer fields, one is mandatory, the other is not.")
class IncompatibleParameterPageTest {

    @Nested
    @DisplayName("Submit an empty form")
    class EmptyFormTest {

        private IntegrationTestContext appContext;

        @BeforeEach
        void initContext() {
            appContext = IntegrationTestContext.builder()
                    .withSingleton(IncompatibleParameterPage.class)
                    .build();
        }


        @Test
        void test() {
            var client = appContext.openPage(IncompatibleParameterPage.class);
            var document = client.getDocument();
            var button = document.getElementByTagName("button");

            button.click();

            assertThat(integerFieldMandatoryMessage(document).getInnerText()).isEqualTo("Benutzerdefinierte Pflichtfeldmeldung");
            assertThat(integerFieldMandatory(document).getAttribute("class")).contains("error");
            assertThat(integerFieldMandatoryLabel(document).getAttribute("class")).contains("error");
            assertThat(integerFieldMandatoryStyledLabel(document).getAttribute("style")).contains("color: red");
            assertThat(integerFieldMandatoryStyledLabel(document).getAttribute("style")).contains("font-weight: bold");

            assertThat(integerField(document).getInnerText()).isEmpty();
            assertThat(integerFieldMessage(document).getInnerText()).isEmpty();
            assertThat(integerField(document).getAttribute("class")).doesNotContain("error");
        }

    }

    @Nested
    @DisplayName("Submit a form with invalid data in both fields")
    class InvalidDataTest {

        private IntegrationTestContext appContext;

        @BeforeEach
        void initContext() {
            appContext = IntegrationTestContext.builder()
                    .withSingleton(IncompatibleParameterPage.class)
                    .build();
        }

        @Test
        void test() {
            var client = appContext.openPage(IncompatibleParameterPage.class);
            var document = client.getDocument();
            integerFieldMandatory(document).setValue("abc");
            integerField(document).setValue("def");
            var button = document.getElementByTagName("button");

            button.click();

            assertThat(integerFieldMandatory(document).getAttribute("class")).contains("error");
            assertThat(integerFieldMandatoryMessage(document).getInnerText()).isEqualTo("Ungültige Eingabe");
            assertThat(integerFieldMandatoryLabel(document).getAttribute("class")).contains("error");
            assertThat(integerFieldMandatoryStyledLabel(document).getAttribute("style")).contains("color: red");


            // Verify error CSS class is added to both fields with validation errors
            assertThat(integerField(document).getAttribute("class")).contains("error");
            assertThat(integerFieldLabel(document).getAttribute("class")).contains("error");
            assertThat(integerFieldMessage(document).getInnerText()).isEqualTo("Ungültige Eingabe");
        }

    }

    @Nested
    @DisplayName("Error CSS class is removed when field value changes")
    class ErrorClassRemovalTest {

        private IntegrationTestContext appContext;

        @BeforeEach
        void initContext() {
            appContext = IntegrationTestContext.builder()
                    .withSingleton(IncompatibleParameterPage.class)
                    .build();
        }

        @Test
        void test() {
            var client = appContext.openPage(IncompatibleParameterPage.class);
            var document = client.getDocument();
            var button = document.getElementByTagName("button");

            // Submit empty form to trigger validation error
            button.click();

            // Verify error class is present
            assertThat(integerFieldMandatory(document).getAttribute("class")).contains("error");

            // User corrects the value
            integerFieldMandatory(document).setValue("42");

            // Verify error state is removed after value change
            assertThat(integerFieldMandatory(document).getAttribute("class")).isEmpty();
            assertThat(integerFieldMandatoryLabel(document).getAttribute("class")).doesNotContain("error");
            assertThat(integerFieldMandatoryStyledLabel(document).getAttribute("style")).isNullOrEmpty();
            assertThat(integerFieldMandatoryMessage(document).getInnerText()).isEmpty();
        }

    }

    InputElement integerField(Document document) {
        return (InputElement) document.getElementById("integerField");
    }

    InputElement integerFieldMandatory(Document document) {
        return (InputElement) document.getElementById("integerFieldMandatory");
    }

    ElementImpl integerFieldMessage(Document document) {
        return messageElements(document)
                .filter(e -> e.getAttribute("message-for").equals("integerField"))
                .findFirst().orElseThrow();
    }

    ElementImpl integerFieldMandatoryMessage(Document document) {
        return messageElements(document)
                .filter(e -> e.getAttribute("message-for").equals("integerFieldMandatory"))
                .findFirst().orElseThrow();
    }

    private Element integerFieldLabel(Document document) {
        return document.getElementsByTagName("label").stream()
                .filter(e -> ((Element) e).getAttribute("for").equals("integerField"))
                .map(Element.class::cast)
                .findFirst().orElseThrow();
    }

    private Element integerFieldMandatoryLabel(Document document) {
        return document.getElementsByTagName("label").stream()
                .filter(e -> ((Element) e).getAttribute("for").equals("integerFieldMandatory"))
                .map(Element.class::cast)
                .findFirst().orElseThrow();
    }

    private Element integerFieldMandatoryStyledLabel(Document document) {
        return document.getElementById("integerFieldMandatoryStyledLabel");
    }

    Stream<ElementImpl> messageElements(Document document) {
        return document.getElementsByTagName("m:message").stream()
                .filter(ElementImpl.class::isInstance)
                .map(ElementImpl.class::cast);
    }
}
