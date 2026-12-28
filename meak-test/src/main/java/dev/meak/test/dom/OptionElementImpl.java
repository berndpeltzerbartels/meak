package dev.meak.test.dom;

import dev.meak.test.js.Event;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OptionElementImpl extends ElementImpl implements OptionElement {

    public boolean selected;
    private String value;

    public OptionElementImpl() {
        super("option");
    }

    @Override
    public void select() {
        changeSelection(true);
    }

    @Override
    public void deselect() {
        changeSelection(false);
    }

    private void changeSelection(boolean state) {
        if (selected == state) return;
        selected = state;
        var select = findParentSelect();
        if (select != null) {
            select.updateSelectionState(this);
            select.fireEvent("change", new Event("change"));
        }
    }

    @SuppressWarnings("unused")
    void setSelected(boolean selected) {
        this.selected = selected;
        var select = findParentSelect();
        if (select != null) {
            select.updateSelectionState(this);
        }
    }

    SelectElementImpl findParentSelect() {
        var parent = this.getParentNode();
        while (parent != null && !(parent instanceof SelectElementImpl)) {
            parent = parent.getParentNode();
        }
        return (SelectElementImpl) parent;
    }

}
