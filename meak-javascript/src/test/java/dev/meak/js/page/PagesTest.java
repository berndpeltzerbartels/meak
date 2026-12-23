package dev.meak.js.page;

import dev.meak.js.Javascript;
import dev.meak.test.js.JSUtil;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;
import java.util.Map;

import static dev.meak.js.JavascriptSource.CLASSES;
import static org.assertj.core.api.Assertions.assertThat;

class PagesTest {
    @Test
    void loadsPathsWelcomePageAndBodyAttributesForEachPage() throws ScriptException {
        var script = Javascript.getScript(CLASSES) + """
                const config = {
                    welcomePageId: 'home',
                    pageIds: ['home', 'details'],
                    pageAttributes: { home: {path: '/home.html'}, details: {path: '/orders/{id}.html'} }
                };
                const pages = new Pages({
                    loadPageBodyAttributes: async id => ({class: id})
                });
                // Template rendering is exercised by NavigationPageTest.
                pages.loadPageHead = async id => id;
                pages.loadPageBody = async id => id;
                const result = {};
                pages.loadPages(config).then(loaded => {
                    result.loaded = loaded === config;
                    result.paths = pages.getAllPaths().join(',');
                    result.welcome = pages.getWelcomePage().bodyAttributes.class;
                    result.details = pages.getPage('details').bodyAttributes.class;
                });
                result;
                """;
        try (var context = JSUtil.context(Map.of())) {
            var result = JSUtil.execute(script, context);
            assertThat(result.getMember("loaded").asBoolean()).isTrue();
            assertThat(result.getMember("paths").asString()).isEqualTo("/home.html,/orders/{id}.html");
            assertThat(result.getMember("welcome").asString()).isEqualTo("home");
            assertThat(result.getMember("details").asString()).isEqualTo("details");
        }
    }
}
