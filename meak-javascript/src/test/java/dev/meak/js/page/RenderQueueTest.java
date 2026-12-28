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

    private String frontletScenario(String scenario) throws ScriptException {
        return run("""
                const container = Object.assign(Object.create(FrontletContainerHandler.prototype), {
                    tag:{appendChild(child){child.parentNode=this;}, removeChild(){}},
                    frontlets:{getFrontletInstance(id) {
                        return {frontlet:{id},root:{},rootHandler:{},dispose(){}};
                    }},
                    addDescendantHandler(){}, removeDescendantHandler(){}, parentData(){},
                    reloadDataAndRefresh(){return Promise.resolve();},
                    handleActionResponseNow(reply){calls.push('applied:'+reply.data.source);}
                });
                function open(id, room) {
                    return container.showFrontlet(id, new FrontletState(lobby, {room}));
                }
                open('Quote', 'A');
                app.messageHandler = {clearMessages(){}};
                const http = Object.assign(Object.create(HttpClient.prototype), {
                    createFrontletRequest(){}, resolveFrontletUri(){}, createFormRequest(){}, resolveFormUri(){},
                    httpConnector:{post(){return pending;}}, handleResponse(reply){return reply;},
                    forward(url){calls.push('redirect:'+url);}
                });
                const button = Object.assign(Object.create(ActionButtonHandler.prototype), {client:http});
                const form = Object.assign(Object.create(FormHandler.prototype), {
                    client:http, resetMessageHandlers(){}, formData(){}, uploads(){},
                    targetContainerHandler:()=>container, frontletId:()=>container.currentFrontletId(),
                    refreshValidatorMessages(){calls.push('validation');}
                });
                function reply() {
                    release({...response('A'), actionProcessing:'FRONTLET', validatorMessages:{isEmpty:()=>false}});
                }
                """ + scenario);
    }

    @Test
    void queuedActionCannotWriteIntoReplacementFrontlet() throws ScriptException {
        assertThat(frontletScenario("""
                const action = button.frontletAction(container);
                PageController.enqueue(() => open('Booking','B'));
                reply();
                action.then(() => container.currentFrontletId() + '/' + calls.join(','));
                """)).isEqualTo("Booking/");
    }

    @Test
    void validationCannotFollowSameFrontletToAnotherRoomAndBack() throws ScriptException {
        assertThat(frontletScenario("""
                const action = form.submit('save');
                open('Quote','B');
                open('Quote','A');
                reply();
                action.then(() => calls.join(','));
                """)).isEmpty();
    }

    @Test
    void staleFormRedirectCannotLeaveNewPage() throws ScriptException {
        assertThat(frontletScenario("""
                const action = form.submit('save');
                pc.resolvedURL = game;
                release({...response('A'), redirectUrl:'/old'});
                action.then(() => calls.join(','));
                """)).isEmpty();
    }

    @Test
    void currentFormRedirectCanEnqueueItsOwnNavigation() throws ScriptException {
        assertThat(frontletScenario("""
                http.forward = url => PageController.enqueue(() => calls.push('redirect:'+url));
                const action = form.submit('save');
                release({...response('A'), redirectUrl:'/next'});
                action.then(() => calls.join(','));
                """)).isEqualTo("redirect:/next");
    }

    @Test
    void ordinaryRefreshDoesNotDiscardPendingAction() throws ScriptException {
        assertThat(frontletScenario("""
                const action = button.frontletAction(container);
                container.refreshForUpdateEvent();
                reply();
                action.then(() => calls.join(','));
                """)).isEqualTo("applied:A");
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

    private static final String DELEGATION_SETUP = """
            app.client = {config:{getFrontletId: id => id}};
            function container(id, frontletId, parameters) {
                const handler = Object.create(FrontletContainerHandler.prototype);
                handler.containerId = id;
                handler.currentFrontletId = () => frontletId;
                handler.frontletParameters = parameters;
                handler.frontletState = {};
                handler.refreshContainerId = () => {};
                handler.parentData = () => pc.page.data;
                handler.reloadDataAndRefresh = () => {
                    calls.push(id+':reload:'+JSON.stringify(handler.frontletParameters));
                    return Promise.resolve();
                };
                handler.refreshDescendantHandlers = data => {
                    calls.push(id+':'+data.load+':'+JSON.stringify(handler.frontletParameters));
                    return Promise.resolve();
                };
                return handler;
            }
            """;

    @Test
    void pushDuringActionReloadsOnlyTheAffectedContainerWithMergedParameters() throws ScriptException {
        assertThat(run(DELEGATION_SETUP + """
                const board = container('board', 'Board', {game:7});
                const sidebar = container('sidebar', 'Sidebar', {});
                const action = {...response('move'), actionSource:PageController.actionSource(board),
                    frontletParameters:{turn:2}};
                const other = {...response('level'), actionSource:PageController.actionSource(sidebar)};
                const push = PageController.enqueue(() => board.refreshForUpdateEvent());
                Promise.all([push, board.handleActionResponse(action), sidebar.handleActionResponse(other)])
                    .then(() => calls.join(','));
                """)).isEqualTo("board:reload:{\"game\":7},board:reload:{\"game\":7,\"turn\":2},sidebar:AFTER_ACTION:{}");
    }

    @Test
    void delegatedResponseOfTheSameControllerKeepsServerModelAndMergesParameters() throws ScriptException {
        assertThat(run(DELEGATION_SETUP + """
                const origin = container('list', 'Detail', {});
                const target = container('detail', 'Detail', {customerId:7});
                app.frontletContainers.get = id => id === 'detail' ? target : undefined;
                origin.handleActionResponseNow({...response('select'), nextFrontletId:'Detail',
                    frontletContainerId:'detail', frontletParameters:{page:2}}).then(() => calls.join(','));
                """)).isEqualTo("detail:AFTER_ACTION:{\"customerId\":7,\"page\":2}");
    }

    @Test
    void delegatedResponseOfAnotherControllerReloadsTheVisibleTargetWithMergedParameters() throws ScriptException {
        assertThat(run(DELEGATION_SETUP + """
                const origin = container('list', 'CustomerList', {});
                const target = container('detail', 'Detail', {customerId:7});
                app.frontletContainers.get = id => id === 'detail' ? target : undefined;
                origin.handleActionResponseNow({...response('select'), nextFrontletId:'Detail',
                    frontletContainerId:'detail', frontletParameters:{page:2}}).then(() => calls.join(','));
                """)).isEqualTo("detail:reload:{\"customerId\":7,\"page\":2}");
    }

    @Test
    void unknownFrontletUrlDeferredByTheServerFailsWithAClearMessage() throws ScriptException {
        assertThat(run(DELEGATION_SETUP + """
                app.client.config.frontletAttributes = {Quote:{url:'/quote'}};
                const target = container('main', 'Lobby', {});
                let message;
                try {
                    target.handleActionResponseNow({...response('select'), nextFrontletId:'/qoute'});
                } catch (e) {
                    message = e.message;
                }
                Promise.resolve(message + '|' + calls.join(','));
                """)).isEqualTo("Frontlet URL /qoute is neither served by this MEAK runtime nor listed "
                + "by any configured distributed host|");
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
