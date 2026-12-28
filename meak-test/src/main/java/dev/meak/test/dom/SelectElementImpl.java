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
        var options = this.getElementsByTagName("option");
        for (var i = 0; i < options.length; i++) {
            var option = (OptionElementImpl) options.item(i);
            if (java.util.Objects.equals(value, option.getValue())) {
                option.selected = true;
                updateSelectionState(option);
                return;
            }
        }
        if (!isMultiple()) {
            for (var option : options.list()) ((OptionElementImpl) option).selected = false;
            selectedOptions.clear();
            selectedIndex = -1;
        }
        this.value = value;
    }


    void updateSelectionState(OptionElementImpl optionElement) {
        if (isMultiple()) {
            updateMultipleSelectionState(optionElement);
        } else {
            updateSingleSelectionState(optionElement);
        }
    }

    void updateSingleSelectionState(OptionElementImpl optionElement) {
        selectedOptions.clear();
        selectedIndex = -1;
        value = "";
        if (optionElement.isSelected()) {
            for (var option : getOptions().list()) {
                ((OptionElementImpl) option).selected = option == optionElement;
            }
        }
        var options = this.getElementsByTagName("option");
        for (var i = 0; i < options.length; i++) {
            var option = (OptionElement) options.item(i);
            if (option.isSelected()) {
                selectedOptions.addNode(option);
                this.value = option.getAttribute("value");
                this.selectedIndex = i;
                return;
            }
        }
    }

    void updateMultipleSelectionState(OptionElement option) {
        var selectedList = this.selectedOptions.list();
        selectedOptions.clear();
        for (var i = 0; i < getOptions().length; i++) {
            var opt = (OptionElementImpl) getOptions().item(i);
            if (opt.isSelected()) {
                selectedOptions.addNode(opt);
                // Update the value attribute by concatenating selected option values

                if (opt == option) {
                    this.selectedIndex = i;
                }
            } else {
                // If the option is not selected, we remove it from the selected options
                selectedList.remove(opt);
            }
        }
        if (selectedList.isEmpty()) {
            this.selectedIndex = -1;
        }
        value = selectedList.stream().filter(OptionElementImpl.class::isInstance).map(OptionElementImpl.class::cast).
                map(OptionElementImpl::getValue).collect(Collectors.joining(","));
    }

    // called by graalvm
    @SuppressWarnings("unused")
    NodeList getOptions() {
        return this.getElementsByTagName("option");
    }

    private boolean isMultiple() {
        return "multiple".equals(getAttribute("multiple"));
    }
}
