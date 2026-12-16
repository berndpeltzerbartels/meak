package dev.meak.context;

import lombok.Data;
import dev.meak.html.HtmlParser;
import dev.meak.resource.Resources;
import dev.meak.test.dom.Document;
import dev.meak.test.dom.Element;
import dev.meak.test.dom.ElementMapper;
import dev.meak.test.dom.Window;
import dev.meak.test.js.Console;
import dev.meak.test.js.LocalStorage;
import dev.meak.test.js.SessionStorage;
import org.graalvm.polyglot.Value;
import org.graalvm.polyglot.proxy.ProxyExecutable;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.function.Function;

import static java.net.URLEncoder.encode;

@Data
class HtmlObjects {

    private Document document;
    private LocalStorage localStorage;
    private SessionStorage sessionStorage;
    private Window window;
    private Console console;

    private final Function<String, Element> htmlToElement;
    private final Function<String, String> atob;
    private final Function<String, String> encodeURIComponent = HtmlObjects::encodeURIComponent;
    private final ProxyExecutable setTimeout = HtmlObjects::setTimeout;

    HtmlObjects() {
        this.htmlToElement = HtmlObjects::htmlToElement;
        this.atob = HtmlObjects::atob;
        this.console = new Console();
        this.init();
    }

    /**
     * Parst HTML robust (HTML5-Regeln) und liefert die Wurzel: bevorzugt <html>, sonst <body>.
     */
    public static Element htmlToElement(String content) {
        var htmlDoc = new HtmlParser().parse(content);
        return ElementMapper.map(htmlDoc.getDocumentElement());
    }

    public static Object setTimeout(Value... args) {
        var func = args[0];
        var time = args.length > 1 ? args[1].asInt() : 0;
        if (time <= 0) {
            func.executeVoid();
        }
        return 1;
    }

    public static String atob(String base64) {
        StringBuilder input = new StringBuilder(base64.replace("-", "+").replace("_", "/"));
        while (input.length() % 4 != 0) input.append("=");
        byte[] decoded = Base64.getDecoder().decode(input.toString());
        return new String(decoded, StandardCharsets.UTF_8);
    }

    public static String encodeURIComponent(String uri) {
        return encode(uri, StandardCharsets.UTF_8);
    }

    void reset() {
        localStorage.reset();
        sessionStorage.reset();
        window.reset();
    }

    private void init() {
        String content = new Resources()
                .getByPath("default-index.html")
                .getContent();

        // Toleranter HTML5-Parser, keine hübsche Formatierung (beibehaltung der Eingabe-Struktur)
        this.document = Document.of(content);
        this.localStorage = new LocalStorage();
        this.sessionStorage = new SessionStorage();
        this.window = new Window(document.getLocation(), document, localStorage, sessionStorage, console);
        if (document instanceof dev.meak.test.dom.DocumentImpl documentImpl) {
            documentImpl.setDefaultView(window);
        }
    }
}
