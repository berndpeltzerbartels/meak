package test.api;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.IntegrationTestContext;
import dev.meak.test.dom.OptionElement;
import org.junit.jupiter.api.Test;
import test.api.shop.MultipleChoicePage;

import static org.assertj.core.api.Assertions.assertThat;

@MeakTest(MultipleChoicePage.class)
class MultipleChoiceTest {
    @Test
    void submitsOnlyTheCurrentSelectionInOptionOrder(IntegrationTestContext context) {
        var doc = context.openPage(MultipleChoicePage.class).getDocument();
        var first = doc.getElementById("a", OptionElement.class);
        var second = doc.getElementById("b", OptionElement.class);
        var third = doc.getElementById("c", OptionElement.class);
        assertThat(first.isSelected()).isTrue();
        assertThat(second.isSelected()).isFalse();
        assertThat(third.isSelected()).isTrue();
        first.deselect();
        second.select();
        doc.getElementById("submit").click();
        assertThat(context.getSingleton(MultipleChoicePage.class).saved.codes()).containsExactly("b", "c");
    }
}
