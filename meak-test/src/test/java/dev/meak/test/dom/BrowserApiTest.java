package dev.meak.test.dom;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BrowserApiTest {
    @Test
    void resettingWindowClearsNavigationAndScrollState() {
        var window = new Window(new Location("/shop", "https://example.org/shop"));
        window.location.replace("checkout?q=2");
        window.history.pushState(Map.of("seats", 2), "Order");
        window.scrollTo(5, 120);
        window.reset();
        assertThat(window.location.href).isNull();
        assertThat(window.location.search).isNull();
        assertThat(window.history.getEntries()).isEmpty();
        assertThat(window.history.getCurrentState()).isNull();
        assertThat(window.getScrollX()).isZero();
        assertThat(window.getScrollY()).isZero();
        assertThat(window.getScrollToCallCount()).isZero();
    }

    @Test
    void insertingAFragmentMovesItsChildrenAndKeepsSiblingLinks() {
        var doc = Document.of("<html><body><main></main></body></html>");
        var main = doc.getBody().getFirstChild();
        var marker = doc.createComment("end");
        main.appendChild(marker);
        var fragment = doc.createDocumentFragment();
        var label = doc.createElement("label");
        label.setId("label");
        label.setClassName("field important");
        label.appendChild(doc.createTextNode("Name"));
        fragment.appendChild(label);
        main.insertBefore(fragment, marker);

        assertThat(fragment.getChildNodes().isEmpty()).isTrue();
        assertThat(main.contains(label)).isTrue();
        assertThat(label.getParentElement()).isSameAs(main);
        assertThat(label.getNextSibling()).isSameAs(marker);
        assertThat(label.getTagName()).isEqualTo("LABEL");
        assertThat(label.getAttributeNames()).contains("id");
        assertThat(label.getAttributes()).containsEntry("id", "label");
        assertThat(label.getCssClasses()).containsExactlyInAnyOrder("field", "important");
        var copy = (Element) label.cloneNode();
        copy.setId("copy");
        main.appendChild(copy);
        main.removeChild(label);
        assertThat(label.isConnected()).isFalse();
        assertThat(doc.getElementById("copy").asHTML()).contains("Name");
        assertThat(doc.getElementById("label")).isNull();
    }

    @Test
    void fragmentCloneHasIndependentCommentAndChildList() {
        var doc = Document.of("<html></html>");
        var original = doc.createDocumentFragment();
        var marker = doc.createComment("start");
        original.appendChild(marker);
        original.appendChild(doc.createTextNode("Name"));
        var copy = original.cloneNode();
        var clonedMarker = (CommentNode) copy.getFirstChild();
        clonedMarker.setData("copy");
        assertThat(clonedMarker.getNodeValue()).isEqualTo("copy");
        assertThat(marker.getData()).isEqualTo("start");
        assertThat(copy.asString()).contains("copy", "Name");
        var snapshot = new NodeList(copy.getChildNodes().list());
        snapshot.remove(clonedMarker);
        assertThat(snapshot.length).isOne();
        assertThat(snapshot.item(0).asString()).isEqualTo("Name");
        assertThat(copy.getChildNodes().length).isEqualTo(2);
    }

    @Test
    void removingAClassKeepsRemainingTokensInOrder() {
        var button = (ElementImpl) Element.of("<button class=\"primary wide active\" disabled=\"disabled\">Save</button>");
        assertThat(button.isDisabled()).isTrue();
        button.setDisabled(false);
        assertThat(button.isDisabled()).isFalse();
        button.classList.remove("wide");
        assertThat(button.classList.item(1)).isEqualTo("active");
        assertThat(button.classList.length).isEqualTo(2);
    }

    @Test
    void documentMetadataAndCookieAliasesAreLocalToEachDocument() {
        var doc = Document.of("<html><body></body></html>");
        doc.setTitle("Order");
        assertThat(doc.getHead().querySelector("title").getInnerText()).isEqualTo("Order");
        doc.setTitle("Saved");
        assertThat(doc.getTitle()).isEqualTo("Saved");
        assertThat(doc.getElementsByTagName("title").length).isOne();
        doc.setCookie("theme=light");
        assertThat(doc.getCookies()).isEqualTo("theme=light");
        doc.setCookies("locale=de");
        assertThat(doc.getCookie()).isEqualTo("locale=de");
        assertThat(Document.of("<html></html>").getCookie()).isEmpty();
    }

    @Test
    void selectedFileIsCopiedAndCanBeReplacedOrCleared() {
        var files = new TestFileList();
        var file = new TestFile("data", null, new byte[]{1, 2});
        files.setFile(file);
        assertThat(files.getLength()).isOne();
        assertThat(files.getSize()).isOne();
        assertThat(files.get(0)).isSameAs(file);
        assertThat(files.item(1)).isNull();
        assertThat(file.getType()).isEqualTo("application/octet-stream");
        assertThat(file.getSize()).isEqualTo(2);
        file.getBytes()[0] = 9;
        assertThat(file.getBytes()).containsExactly(1, 2);
        assertThatThrownBy(() -> files.set(0, null)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> files.remove(0)).isInstanceOf(UnsupportedOperationException.class);
        files.setFile(new TestFile("empty", "text/plain", null));
        assertThat(files.item(0).getSize()).isZero();
        files.setFile(null);
        assertThat(files.getLength()).isZero();
    }
}
