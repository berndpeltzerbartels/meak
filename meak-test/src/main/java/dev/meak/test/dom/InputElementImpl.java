package dev.meak.test.dom;

import lombok.Getter;
import lombok.Setter;
import dev.meak.test.js.Event;
import org.graalvm.polyglot.Value;

@Getter
@Setter
public class InputElementImpl extends ElementImpl implements InputElement {

    private String value;
    private boolean checked;
    private String type;
    private final TestFileList files = new TestFileList();

    public InputElementImpl() {
        super("input");
    }

    protected InputElementImpl(String name) {
        super(name);
    }

    @Override
    public void putMember(String key, Value value) {
        // Rendering input.value in JavaScript never simulates user interaction.
        if ("value".equals(key)) {
            this.value = GraalVMUtils.convertValue(String.class, value);
            return;
        }
        super.putMember(key, value);
    }

    @Override
    public void setValue(String value) {
        this.value = value;
        // The Java test API models a committed user edit.
        fireEvent("change", new Event("change"));
    }

    @Override
    public void setFile(String fileName, String contentType, byte[] bytes) {
        this.files.setFile(new TestFile(fileName, contentType, bytes));
        fireEvent("change", new Event("change"));
    }

    @Override
    public void setFile(String fileName, byte[] bytes) {
        setFile(fileName, "application/octet-stream", bytes);
    }

    private void onClick() {
        this.checked = !this.checked;
    }


    @Override
    public void setAttribute(String name, String value) {
        if (name.equals("type")) {
            if ("checkbox".equals(value) || "radio".equals(value)) {
                this.checked = false; // Reset checked state for checkbox/radio inputs
                addEventListener("click", event -> {
                    if ("checkbox".equals(type) || "radio".equals(type)) {
                        onClick();
                    }
                    return null;
                });
            }

        }
        super.setAttribute(name, value);
    }
}
