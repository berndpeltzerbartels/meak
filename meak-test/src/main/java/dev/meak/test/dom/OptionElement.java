package dev.meak.test.dom;

public interface OptionElement extends Element {
    void select();

    void deselect();

    boolean isSelected();
}
