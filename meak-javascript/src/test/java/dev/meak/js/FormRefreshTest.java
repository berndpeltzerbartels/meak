package dev.meak.js;

import dev.meak.context.PolyglotPromises;
import dev.meak.test.js.JSUtil;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;

import static dev.meak.js.JavascriptSource.CLASSES;
import static dev.meak.js.JavascriptSource.FUNCTIONS;
import static org.assertj.core.api.Assertions.assertThat;

class FormRefreshTest {
    private String run(String scenario) throws ScriptException {
        var script = Javascript.getScript(CLASSES, FUNCTIONS) + """
                var app = { pageController: { resolvedURL: {} } };
                var requests = [];
                var form = Object.assign(Object.create(FormHandler.prototype), {
                    bindingExpression: {evaluate: () => 'game'},
                    frontletId: () => 'Sidebar',
                    globalMessageHandlers: [], messageHandlers: {},
                    client: { loadFormData: () => new Promise((resolve, reject) =>
                        requests.push({reject, complete(level = '4') {
                            resolve({formData:new Data({game:{level,color:'w',name:'loaded'}})});
                        }})) }
                });
                function field(binding) {
                    return {binding, refresh() {}, refreshFormData(data) { this.value = data.getValue([binding]); }};
                }
                var level = field('level'), white = field('color'), black = field('color'), name = field('name');
                var group = Object.create(TagHandler.prototype);
                group.refresh = () => {};
                group.descendantHandlers = [level, white, black, name];
                form.descendantHandlers = [group];
                """ + scenario;
        return PolyglotPromises.await(JSUtil.execute(script)).toString();
    }

    @Test
    void queuedChangeSurvivesReplacementByActionData() throws ScriptException {
        assertThat(run("""
                const submitted = [];
                form.actionOnChangeExpression = {evaluate: () => 'load'};
                form.submit = () => { submitted.push(level.value); return Promise.resolve(); };
                const older = form.refresh(new Data({}));
                level.value = '8';
                form.onFormValueChanges(level, 'change');
                const action = new Data({});
                action.actionFormDataKeys = ['game'];
                action.actionFormData = new Data({game:{level:'2', name:'updated'}});
                form.refresh(action).then(() => {
                    requests[0].complete('4');
                    return older;
                }).then(() => submitted.join('/') + ':' + name.value);
                """)).isEqualTo("8:updated");
    }

    @Test
    void queuedChangeKeepsLatestValueWhenFirstActionRefreshesForm() throws ScriptException {
        assertThat(run("""
                const submitted = [];
                form.actionOnChangeExpression = {evaluate: () => 'load'};
                form.actionOnChange = 'load';
                let finish;
                form.submit = () => {
                    submitted.push(level.value);
                    return new Promise(resolve => finish = resolve);
                };
                level.value = '2';
                const first = form.runActionOnChange();
                level.value = '3';
                form.onFormValueChanges(level, 'change');
                level.value = '8';
                form.onFormValueChanges(level, 'change');
                const refresh = form.refresh(new Data({}));
                requests[0].complete('2');
                finish(refresh);
                first.then(() => submitted.join('/') + ':' + name.value);
                """)).isEqualTo("2/8:loaded");
    }

    @Test
    void olderRefreshDoesNotDispatchChangeBeforeLatestModelArrives() throws ScriptException {
        assertThat(run("""
                const submitted = [];
                form.actionOnChangeExpression = {evaluate: () => 'load'};
                form.submit = () => { submitted.push(level.value + '/' + name.value); return Promise.resolve(); };
                const older = form.refresh(new Data({}));
                const newer = form.refresh(new Data({}));
                level.value = '8';
                form.onFormValueChanges(level, 'change');
                requests[0].complete('2');
                older.then(() => {
                    requests[1].complete('4');
                    return newer;
                }).then(() => submitted.join(','));
                """)).isEqualTo("8/loaded");
    }

    @Test
    void pendingModelCannotOverwriteNewerEditsButNextRefreshStillApplies() throws ScriptException {
        assertThat(run("""
                var first = form.refresh(new Data({}));
                level.value = '8';
                black.value = 'b';
                form.onFormValueChanges(level);
                form.onFormValueChanges(black);
                requests[0].complete();
                first.then(() => {
                    const initial = [level.value, white.value, black.value, name.value].join('/');
                    const second = form.refresh(new Data({}));
                    requests[1].complete();
                    return second.then(() => initial + ':' + level.value + '/' + white.value);
                });
                """)).isEqualTo("8//b/loaded:4/w");
    }

    @Test
    void editDuringFrontletEventLoadSurvivesItsSubsequentFormLoad() throws ScriptException {
        assertThat(run("""
                const initial = form.refresh(new Data({}));
                requests[0].complete();
                initial.then(async () => {
                    let release;
                    app.client = {loadFrontletData: () => new Promise(resolve => release = resolve)};
                    const sidebar = Object.assign(Object.create(FrontletContainerHandler.prototype), {
                        frontletState: {}, frontletInstance: {}, parentData: () => new Data({}),
                        frontletParameters: {}, modalParameters: {},
                        refreshDescendantHandlers(data) {
                            const refresh = form.refresh(data);
                            requests[1].complete('4');
                            return refresh;
                        }
                    });
                    const update = sidebar.refreshForUpdateEvent();
                    level.value = '8';
                    form.onFormValueChanges(level, 'input');
                    release({data: new Data({})});
                    await update;
                    const kept = level.value;
                    const ordinary = form.refresh(new Data({}));
                    requests[2].complete('5');
                    await ordinary;
                    return kept + '/' + level.value;
                });
                """)).isEqualTo("8/5");
    }

    @Test
    void olderModelArrivingLastCannotReplaceNewerModel() throws ScriptException {
        assertThat(run("""
                const older = form.refresh(new Data({}));
                const newer = form.refresh(new Data({}));
                requests[1].complete('6');
                newer.then(() => {
                    requests[0].complete('2');
                    return older;
                }).then(() => level.value);
                """)).isEqualTo("6");
    }

    @Test
    void olderCompletionCannotStopTrackingInputForPendingModel() throws ScriptException {
        assertThat(run("""
                const older = form.refresh(new Data({}));
                const newer = form.refresh(new Data({}));
                requests[0].complete('2');
                older.then(() => {
                    const before = level.value;
                    level.value = '8';
                    form.onFormValueChanges(level);
                    requests[1].complete('6');
                    return newer.then(() => [before, level.value, name.value].join('/'));
                });
                """)).isEqualTo("/8/loaded");
    }

    @Test
    void actionDataSupersedesOutstandingModelWithoutAnotherRequest() throws ScriptException {
        assertThat(run("""
                const older = form.refresh(new Data({}));
                const action = new Data({});
                action.actionFormDataKeys = ['game'];
                action.actionFormData = new Data({game:{level:'7'}});
                form.refresh(action).then(() => {
                    requests[0].complete();
                    return older;
                }).then(() => level.value + '/' + requests.length);
                """)).isEqualTo("7/1");
    }

    @Test
    void retryAfterFailureCanLoadAndProtectNewInput() throws ScriptException {
        assertThat(run("""
                const failed = form.refresh(new Data({}));
                requests[0].reject(new Error('offline'));
                failed.catch(error => {
                    const retry = form.refresh(new Data({}));
                    level.value = '8';
                    form.onFormValueChanges(level);
                    requests[1].complete();
                    return retry.then(() => [error.message, level.value, name.value].join('/'));
                });
                """)).isEqualTo("offline/8/loaded");
    }
}
