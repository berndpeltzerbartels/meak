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
import java.util.Map;

import static dev.meak.js.JavascriptSource.CLASSES;
import static dev.meak.js.JavascriptSource.EVENT_REGISTRY;
import static dev.meak.js.JavascriptSource.FUNCTIONS;
import static org.assertj.core.api.Assertions.assertThat;

class RenderQueueTest {
    private String run(String scenario) throws ScriptException {
        var script = Javascript.getScript(EVENT_REGISTRY, FUNCTIONS, CLASSES) + """
                var calls = [];
                var release;
                var pending = new Promise(resolve => release = resolve);
                var app = {
                    renderQueue: Promise.resolve(),
                    frontletContainers: { deactivateAll() {}, handleUpdateEventsNow() {} },
                    eventPublisher: { publish() {} },
                    history: { appendPage() {} }
                };
                function locationFor(name) {
                    return {page:{name,updateEventKeys:[name]}, url:'/'+name, normalizedPath:'/'+name,
                        urlParameters:{}, pathVariablesAsMap(){return {};}};
                }
                var lobby = locationFor('lobby'), game = locationFor('game');
                var client = {loadPageData(loc) { calls.push('load:'+loc.page.name); return pending; }};
                var pc = app.pageController = new PageController(client, {}, {}, {resolve(){return game;}}, {});
                pc.page = lobby.page;
                pc.resolvedURL = lobby;
                pc.htmlTagHandler = {
                    refresh(data){ calls.push(pc.page.name+':'+data.source); return Promise.resolve(); },
                    unbindPage(){}, bindPage(page){calls.push('bind:'+page.name);}, getTitle(){return '';}
                };
                function response(source) {
                    var data = new Data({});
                    data.source = source;
                    return {status:200, data, updateEventKeys:[]};
                }
                """ + scenario;
        return PolyglotPromises.await(JSUtil.execute(script, Map.of(
                "console", new Console(),
                "document", Document.of("<html><head><title></title></head><body></body></html>"),
                "window", new Window(new Location())))).toString();
    }

    @Test
    void delayedLobbyRefreshCannotWriteIntoGamePage() throws ScriptException {
        assertThat(run("""
                pc.handleUpdateEvents(['lobby']);
                Promise.resolve().then(() => {
                    const navigation = pc.handleActionResponse({...response('move'), nextURL:'/game'});
                    release(response('push'));
                    return navigation;
                }).then(() => calls.join(','));
                """)).isEqualTo("load:lobby,lobby:push,bind:game,game:move");
    }

    @Test
    void queuedPushChecksSubscriptionAfterNavigation() throws ScriptException {
        assertThat(run("""
                pc.handleActionResponse({...response('move'), nextURL:'/game'});
                release(response('old'));
                pc.handleUpdateEvents(['lobby']).then(() => calls.join(','));
                """)).isEqualTo("bind:game,game:move");
    }

    @Test
    void lateActionFromPreviousRouteCannotChangeTheNewPage() throws ScriptException {
        assertThat(run("""
                pc.handleActionResponse({...response('move'), nextURL:'/game'});
                pc.handleActionResponse({...response('old'), sourceURL:lobby}).then(() => calls.join(','));
                """)).isEqualTo("bind:game,game:move");
    }

    @Test
    void modalParentReloadWaitsForOutstandingRefresh() throws ScriptException {
        assertThat(run("""
                const modal = new ModalManager();
                const parent = {refresh(){calls.push('parent');}};
                pc.handleUpdateEvents(['lobby']);
                Promise.resolve().then(() => {
                    const done = modal.handleActionResponse({closeModal:true,reloadModalParent:true}, parent);
                    release(response('push'));
                    return done;
                }).then(() => calls.join(','));
                """)).isEqualTo("load:lobby,lobby:push,parent");
    }

    @Test
    void repeatedNavigationToRemoteFrontletLoadsItsOwnModelWithNewParameters() throws ScriptException {
        assertThat(run("""
                app.client = {config:{getFrontletId: url => 'Quote'}};
                const target = Object.create(FrontletContainerHandler.prototype);
                target.currentFrontletId = () => 'Quote';
                target.frontletParameters = {room:'A', obsolete:true};
                target.frontletState = {};
                target.refreshContainerId = () => {};
                target.parentData = () => pc.page.data;
                target.reloadDataAndRefresh = () => {
                    calls.push('loaded:'+target.frontletParameters.room+':'+target.frontletParameters.obsolete);
                    return Promise.resolve();
                };
                target.refreshDescendantHandlers = () => Promise.resolve(calls.push('empty action data'));
                target.handleActionResponseNow({...response('select'), nextFrontletId:'/quote',
                    frontletParameters:{room:'B'}}).then(() => calls.join(','));
                """)).isEqualTo("loaded:B:undefined");
    }

    @Test
    void frontletActionWaitsBeforeChangingBindings() throws ScriptException {
        assertThat(run("""
                const container = Object.create(FrontletContainerHandler.prototype);
                container.refreshContainerId = () => calls.push('parameters');
                container.frontletState = {};
                container.refreshDescendantHandlers = () => {
                    calls.push('frontlet');
                    return Promise.resolve();
                };
                pc.handleUpdateEvents(['lobby']);
                Promise.resolve().then(() => {
                    const done = container.handleActionResponse(response('edit'));
                    release(response('push'));
                    return done;
                }).then(() => calls.join(','));
                """)).isEqualTo("load:lobby,lobby:push,parameters,frontlet");
    }

    @Test
    void redirectDuringRefreshFinishesInsideTheSameQueueTask() throws ScriptException {
        assertThat(run("""
                pc.initBuffer = () => Promise.resolve();
                pc.commitBuffer = () => Promise.resolve();
                client.loadPageData = loc => {
                    calls.push('load:'+loc.page.name);
                    return Promise.resolve(loc === lobby ? {nextURL:'/game'} : response('board'));
                };
                pc.handleUpdateEvents(['lobby']).then(() => calls.join(','));
                """)).isEqualTo("load:lobby,load:game,bind:game,game:board");
    }
}
