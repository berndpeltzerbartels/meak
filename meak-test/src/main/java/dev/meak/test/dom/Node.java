package dev.meak.test.dom;

public interface Node {

    int ELEMENT_NODE = 1;
    int TEXT_NODE = 3;
    int COMMENT_NODE = 8;
    int DOCUMENT_FRAGMENT_NODE = 11;

    default boolean contains(Node other) {
        for (Node node = other; node != null; node = node.getParentNode()) {
            if (node == this) return true;
        }
        return false;
    }

    default boolean isConnected() {
        return getParentNode() != null && getParentNode().isConnected();
    }

    void remove();

    Node cloneNode();

    void appendChild(Node node);

    // Non standard methods for testing purposes

    Node getParentNode();

    Node getFirstChild();

    Node getNextSibling();

    NodeList getChildNodes();

    Node getParentElement();

    String asString();

    default String asHTML() {
        return asString();
    }

    void removeChild(Node b);

    void insertBefore(Node b, Node a);

    NodeList getElementsByTagName(String name);
}
