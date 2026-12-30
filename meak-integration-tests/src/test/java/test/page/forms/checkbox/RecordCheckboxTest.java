package test.page.forms.checkbox;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RecordCheckboxTest {
    @Test
    void uncheckedCheckboxBindsToFalseOnRecord() {
        var context = IntegrationTestContext.builder().withSingleton(RecordCheckboxPage.class).build();
        var doc = context.openPage(RecordCheckboxPage.class).getDocument();
        assertThat(doc.getInputElementById("enabled").isChecked()).isTrue();
        doc.getElementById("enabled").click();
        doc.getElementById("save").click();
        assertThat(doc.getInputElementById("enabled").isChecked()).isFalse();
    }
}
