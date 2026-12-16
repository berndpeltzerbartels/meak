package dev.meak.js.store;

import dev.meak.js.Javascript;
import dev.meak.test.js.JSUtil;
import dev.meak.test.js.LocalStorage;
import dev.meak.test.js.SessionStorage;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;
import java.util.Map;

import static dev.meak.js.JavascriptSource.CLASSES;
import static org.assertj.core.api.Assertions.assertThat;

class StoreUpdaterTest {

    @Test
    void skipsMissingStorageBlocksInCompactResponses() throws ScriptException {
        var script = Javascript.getScript(CLASSES) + """
                var window = { addEventListener: function() {} };
                var publishedEvents = [];
                var eventPublisher = { publish: function(eventKey) { publishedEvents.push(eventKey); } };
                var app = {
                    localStorage: new LocalStore(eventPublisher),
                    sessionStorage: new SessionStore(eventPublisher),
                    clientState: new ClientStateStore(eventPublisher)
                };
                var updater = new StoreUpdater();
                updater.updateStores({ data: {} });
                JSON.stringify({ events: publishedEvents.length });
                """;

        var json = JSUtil.execute(script, Map.of(
                "localStorage", new LocalStorage(),
                "sessionStorage", new SessionStorage()
        )).asString();

        assertThat(json).contains("\"events\":0");
    }
}
