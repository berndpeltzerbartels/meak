package dev.meak.test.dom;

public interface TextNode extends Node {
    @SuppressWarnings("unused")
    void setNodeValue(String nodeValue);

    Object getNodeValue();
}
