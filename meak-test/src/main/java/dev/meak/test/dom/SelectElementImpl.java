package dev.meak.test.dom;


import dev.meak.test.js.Event;
import org.graalvm.polyglot.Value;
import lombok.Getter;
import lombok.Setter;

import java.util.stream.Collectors;

@Getter
@Setter
public class SelectElementImpl extends ElementImpl implements SelectElement {

    public NodeList selectedOptions = new NodeList();
    private boolean multiple;
    private String value;
    private int selectedIndex = -1;

    public SelectElementImpl() {
        super("select");
    }


    @Override
    public Object getMember(String key) {
        // Array.from needs indexed access to the selected options in GraalJS.
        return "selectedOptions".equals(key) ? selectedOptions.list() : super.getMember(key);
    }

    @Override
    public void putMember(String key, Value value) {
        if ("value".equals(key)) {
            assignValue(GraalVMUtils.convertValue(String.class, value));
            return;
        }
        super.putMember(key, value);
    }

    @Override
    public void setValue(String value) {
        String previous = this.value;
        assignValue(value);
        if (!java.util.Objects.equals(previous, this.value)) {
            fireEvent("change", new Event("change"));
        }
    }

    private void assignValue(String value) {
        var options = getOptions();
        boolean matched = false;
        for (int i = 0; i < options.length; i++) {
            var option = (OptionElementImpl) options.item(i);
            option.selected = !matched && value != null && value.equals(option.getValue());
            matched |= option.selected;
        }
        updateSelectionState(null);
    }

    void updateSelectionState(OptionElementImpl changed) {
        var options = getOptions();
        selectedOptions.clear();
        selectedIndex = -1;
        for (int i = 0; i < options.length; i++) {
            var option = (OptionElementImpl) options.item(i);
            if (!isMultiple() && changed != null && changed.selected && option != changed) {
                option.selected = false;
            }
            if (option.selected) {
                if (selectedIndex < 0) selectedIndex = i;
                selectedOptions.addNode(option);
            }
        }
        value = selectedOptions.stream()
                .map(option -> ((OptionElementImpl) option).getValue())
                .collect(Collectors.joining(","));
    }

    // called by graalvm
    @SuppressWarnings("unused")
    NodeList getOptions() {
        return this.getElementsByTagName("option");
    }

    public boolean isMultiple() {
        return multiple || hasAttribute("multiple");
    }
}
