package dev.meak.test.dom;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SelectionStateTest {
    @Test
    void multipleSelectionTracksOnlySelectedOptionsInDocumentOrder() {
        var doc = Document.of("""
                <div><select multiple="multiple" id="items">
                  <option value="a">A</option><option value="b">B</option>
                </select></div>
                """);
        var select = doc.getElementById("items", SelectElementImpl.class);
        var a = (OptionElement) select.getChildElements().get(0);
        var b = (OptionElement) select.getChildElements().get(1);
        b.select();
        a.select();
        assertThat(select.getSelectedOptions().list()).containsExactly(a, b);
        assertThat(select.getValue()).isEqualTo("a,b");
        a.deselect();
        assertThat(select.getSelectedOptions().list()).containsExactly(b);
        assertThat(select.getSelectedIndex()).isEqualTo(1);
        b.deselect();
        assertThat(select.getSelectedOptions().isEmpty()).isTrue();
        assertThat(select.getSelectedIndex()).isEqualTo(-1);
    }
}
