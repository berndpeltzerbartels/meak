package dev.meak.js.page;

import dev.meak.js.Javascript;
import dev.meak.test.dom.*;
import dev.meak.test.js.JSUtil;
import dev.meak.utils.io.IOUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static dev.meak.js.JavascriptSource.CLASSES;

class PagesTest {

    private String javascript;
    private DocumentImpl document;

    @BeforeEach
    void init() {
        javascript = Javascript.getScript(CLASSES);
        javascript += IOUtils.getResourceAsString("dev/meak/page/PagesTestMocks.js");
        javascript += "var pages = new Pages(client);";
        document = new DocumentImpl("html");
    }


    @Test
        // TODO
    void getAllPaths() throws ScriptException {
        var testScript = javascript + "pages.getAllPaths();";

        var result = JSUtil.execute(testScript, createBindings());
    }


    // @Test TODO
    @SuppressWarnings("unchecked")
    void loadPages() throws ScriptException {
        var testScript = javascript + "pages.loadPages(config); var result = {pagesLoaded: pages.pages, initializedNodes: initializer.initializedNodes}; result";

        var result = JSUtil.execute(testScript, createBindings());

        /*
        var pages = (Map<String, Object>) result.get("pagesLoaded");

        var initializedNodes = (Collection<Node>) result.get("initializedNodes");
        assertThat(initializedNodes).hasSize(2);

        assertThat(pages).containsKey("default-index.html");
        var page = (Map<String, Object>) pages.get("default-index.html");
        assertThat(page.get("id")).isEqualTo("default-index.html");
        assertThat(page.get("title")).isEqualTo("Title");
        assertThat(((Node[]) page.get("headChildArray"))).hasSize(2);
        assertThat(((Node[]) page.get("bodyChildArray"))).hasSize(1);
        assertThat(page.get("bodyAttributes")).isEqualTo("{\"class\": \"test\"}");
        assertThat(page.get("id")).isEqualTo("default-index.html");

         */

    }

    private Map<String, Object> createBindings() {
        var title = (ElementImpl) document.createElement("title");
        title.setInnerText("Title");

        var style = document.createElement("style");
        var div = document.createElement("div");

        final List<Node[]> nodeArrays = new ArrayList<>();
        nodeArrays.add(new Node[]{title, style});
        nodeArrays.add(new Node[]{div});

        Function<Object, Node[]> nodeListToArray = list -> nodeArrays.remove(0);
        Function<Object, Boolean> isElement = Element.class::isInstance;

        var bindings = new HashMap<String, Object>();
        bindings.put("document", document);
        bindings.put("nodeListToArray", nodeListToArray);
        bindings.put("isElement", isElement);
        Function<String, ElementImpl> htmlToElement = this::htmlToElement;
        bindings.put("htmlToElement", htmlToElement);
        return bindings;
    }

    public ElementImpl htmlToElement(String content) {
        var doc = (DocumentImpl) Document.of(content);
        return doc.getDocumentElement();
    }


}
