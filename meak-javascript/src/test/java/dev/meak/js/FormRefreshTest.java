package dev.meak.js;

import dev.meak.context.PolyglotPromises;
import dev.meak.test.js.JSUtil;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;

import static dev.meak.js.JavascriptSource.CLASSES;
import static dev.meak.js.JavascriptSource.FUNCTIONS;
import static org.assertj.core.api.Assertions.assertThat;

class FormRefreshTest {
    @Test
    void pendingModelCannotOverwriteNewerEditsButNextRefreshStillApplies() throws ScriptException {
        var script = Javascript.getScript(CLASSES, FUNCTIONS) + """
                var app = { pageController: { resolvedURL: {} } };
                var release;
                var form = Object.assign(Object.create(FormHandler.prototype), {
                    bindingExpression: {evaluate: () => 'game'},
                    frontletId: () => 'Sidebar',
                    globalMessageHandlers: [], messageHandlers: {},
                    client: { loadFormData: () => new Promise(resolve => release = () =>
                        resolve({formData:new Data({game:{level:'4',color:'w',name:'loaded'}})})) }
                });
                function field(binding) {
                    return {binding, refresh() {}, refreshFormData(data) { this.value = data.getValue([binding]); }};
                }
                var level = field('level'), white = field('color'), black = field('color'), name = field('name');
                var group = Object.create(TagHandler.prototype);
                group.refresh = () => {};
                group.descendantHandlers = [level, white, black, name];
                form.descendantHandlers = [group];
                var first = form.refresh(new Data({}));
                level.value = '8';
                black.value = 'b';
                form.onFormValueChanges(level);
                form.onFormValueChanges(black);
                release();
                first.then(() => {
                    const initial = [level.value, white.value, black.value, name.value].join('/');
                    const second = form.refresh(new Data({}));
                    release();
                    return second.then(() => initial + ':' + level.value + '/' + white.value);
                });
                """;
        assertThat(PolyglotPromises.await(JSUtil.execute(script)).toString()).isEqualTo("8//b/loaded:4/w");
    }
}
