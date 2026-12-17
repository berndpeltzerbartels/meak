package dev.meak.js;

import dev.meak.resource.Resources;
import dev.meak.test.dom.Document;
import dev.meak.test.dom.Location;
import dev.meak.test.dom.NodeConstants;
import dev.meak.test.dom.Window;
import dev.meak.test.js.Console;
import dev.meak.test.js.JSUtil;
import dev.meak.test.js.LocalStorage;
import dev.meak.test.js.SessionStorage;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;
import java.util.Map;

import static dev.meak.js.JavascriptSource.*;
import static org.assertj.core.api.Assertions.assertThat;

class ApplicationSubmitFormTest {

    @Test
    void submitFormSubmitsMeakFormByHtmlId() throws ScriptException {
        var localStorage = new LocalStorage();
        localStorage.setItem("meak.clientId", "test-client");

        var location = new Location();
        location.setOrigin("http://example.com");
        var window = new Window(location);
        var document = Document.of("""
                <html>
                    <body>
                        <form id="moveForm" m:binding="move"></form>
                    </body>
                </html>
                """);

        var applicationScript = new Resources().getByPath("app.js").getContent();
        var script = applicationScript + "\n"
                + Javascript.getScript(EVENT_REGISTRY, CLASSES, FUNCTIONS) + "\n"
                + """
                class EventSource {
                    constructor(url, options) {
                        this.url = url;
                        this.options = options;
                    }
                
                    close() {
                    }
                }
                
                var app = new Application();
                var submittedAction = null;
                app.tagHandlers = {
                    getHandler(form) {
                        return {
                            type: 'form-handler',
                            submit(action) {
                                submittedAction = action;
                            }
                        };
                    }
                };
                
                app.submitForm('moveForm', 'doMove');
                submittedAction;
                """;

        var result = JSUtil.execute(script, Map.of(
                "window", window,
                "document", document,
                "localStorage", localStorage,
                "sessionStorage", new SessionStorage(),
                "Node", new NodeConstants(),
                "console", new Console()
        )).asString();

        assertThat(result).isEqualTo("doMove");
    }
}
