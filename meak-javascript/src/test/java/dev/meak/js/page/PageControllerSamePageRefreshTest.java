package dev.meak.js.page;

import dev.meak.context.PolyglotPromises;
import dev.meak.js.Javascript;
import dev.meak.test.dom.Document;
import dev.meak.test.dom.Location;
import dev.meak.test.dom.Window;
import dev.meak.test.js.Console;
import dev.meak.test.js.JSUtil;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;

import static dev.meak.js.JavascriptSource.CLASSES;
import static dev.meak.js.JavascriptSource.EVENT_REGISTRY;
import static dev.meak.js.JavascriptSource.FUNCTIONS;
import static org.assertj.core.api.Assertions.assertThat;

class PageControllerSamePageRefreshTest {

    @Test
    void aFailedRequestDoesNotBlockTheNextRender() throws ScriptException {
        var script = Javascript.getScript(EVENT_REGISTRY, FUNCTIONS, CLASSES) + """
                var app = {renderQueue: Promise.resolve()};
                function handleError(error) { throw error; }
                var failed = PageController.enqueue(() => Promise.reject(new Error('offline')));
                var recovered = PageController.enqueue(() => 'online');
                Promise.all([failed.catch(error => error.message), recovered]).then(values => values.join(','));
                """;
        var result = PolyglotPromises.await(JSUtil.execute(script, java.util.Map.of(
                "console", new Console(),
                "document", Document.of("<html><body></body></html>"),
                "window", new Window(new Location())
        )));
        assertThat(result.toString()).isEqualTo("offline,online");
    }

    @Test
    void samePageNavigationRefreshesDataWithoutRebindingPage() throws ScriptException {
        var script = Javascript.getScript(EVENT_REGISTRY, FUNCTIONS, CLASSES) + """
                var calls = [];
                var page = {data: null, updateEventKeys: []};
                var resolved = {
                    page: page,
                    url: '/theme.html',
                    normalizedPath: '/theme.html',
                    urlParameters: {},
                    pathVariablesAsMap: function() { return {}; }
                };
                var app = {
                    renderQueue: Promise.resolve(),
                    frontletContainers: {
                        deactivateAll: function() { calls.push('deactivateAll'); }
                    },
                    eventPublisher: {
                        publish: function(eventType) { calls.push('event:' + eventType); }
                    },
                    history: {
                        appendPage: function(url) { calls.push('history:' + url); }
                    }
                };
                var client = {
                    loadPageData: function(loadedResolved) {
                        calls.push('load:' + loadedResolved.url);
                        return Promise.resolve({
                            status: 200,
                            data: new Data({}),
                            updateEventKeys: []
                        });
                    }
                };
                var controller = new PageController(client, {}, {}, {}, {});
                controller.page = page;
                controller.resolvedURL = resolved;
                controller.htmlTagHandler = {
                    refresh: function(data) { calls.push('refresh'); return Promise.resolve(); },
                    unbindPage: function() { calls.push('unbind'); },
                    bindPage: function() { calls.push('bind'); },
                    getTitle: function() { return 'Title'; }
                };
                controller.displayPageForResolvedURL(resolved)
                    .then(function() { return calls.join(','); });
                """;

        var result = PolyglotPromises.await(JSUtil.execute(script, java.util.Map.of(
                "console", new Console(),
                "document", Document.of("<html><head><title></title></head><body></body></html>"),
                "window", new Window(new Location())
        )));

        assertThat(result.toString())
                .isEqualTo("load:/theme.html,refresh,event:buffer_commited,history:/theme.html,event:page_loaded");
    }

    @Test
    void initialPageIsBoundInBufferUntilModelsHaveLoaded() throws ScriptException {
        var script = Javascript.getScript(EVENT_REGISTRY, FUNCTIONS, CLASSES) + """
                var calls = [];
                var app = {
                    renderQueue: Promise.resolve(),
                    frontletContainers: { deactivateAll() {} },
                    eventPublisher: { publish() {} }
                };
                var controller = new PageController({
                    loadPageData() { return Promise.resolve({status: 200, data: new Data({})}); }
                }, {}, {}, {}, {});
                controller.htmlTagHandler = {
                    bodyTagHandler: {
                        initBuffer() { calls.push('buffer'); return Promise.resolve(); },
                        commitBuffer() { calls.push('commit'); return Promise.resolve(); }
                    },
                    unbindPage() { calls.push('unbind'); },
                    bindPage() { calls.push('bind'); },
                    refresh() { return Promise.resolve().then(() => calls.push('models')); }
                };
                controller.displayPageForResolvedURL({
                    page: {}, url: '/customers.html', urlParameters: {}, pathVariablesAsMap() { return {}; }
                }, true).then(() => calls.join(','));
                """;
        var result = PolyglotPromises.await(JSUtil.execute(script, java.util.Map.of(
                "console", new Console(),
                "document", Document.of("<html><head><title></title></head><body></body></html>"),
                "window", new Window(new Location())
        )));
        assertThat(result.toString()).isEqualTo("buffer,unbind,bind,models,commit");
    }
}
