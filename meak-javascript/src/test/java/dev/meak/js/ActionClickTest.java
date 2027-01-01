package dev.meak.js;

import dev.meak.context.PolyglotPromises;
import dev.meak.test.js.JSUtil;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;

import static dev.meak.js.JavascriptSource.CLASSES;
import static dev.meak.js.JavascriptSource.FUNCTIONS;
import static org.assertj.core.api.Assertions.assertThat;

class ActionClickTest {
    private String run(String scenario) throws ScriptException {
        var script = Javascript.getScript(CLASSES, FUNCTIONS) + """
                (async () => {
                    const results = [];
                    for (const Handler of [ActionButtonHandler, ActionLinkHandler, FormSubmitterHandler]) {
                        const listeners = {};
                        const attributes = {'m:action': 'open'};
                        const element = {
                            tagName: Handler === ActionLinkHandler ? 'A' : 'BUTTON',
                            getAttribute: key => attributes[key],
                            setAttribute: (key, value) => attributes[key] = value,
                            addEventListener: (key, fn) => listeners[key] = fn
                        };
                        const handler = new Handler(element);
                        const calls = [];
                        handler.onClick = () => calls.push(handler.action + ':' + handler.actionParameters.gameId);
                        const render = async id => {
                            await handler.refresh(new Data({}));
                            handler.addParameter('gameId', id);
                        };
                        const down = () => listeners.mousedown?.({button: 0});
                        const click = async (detail = 1) => {
                            let prevented = false;
                            await listeners.click({detail, preventDefault() { prevented = true; }});
                            if (!prevented) throw Error('Native navigation or submit was not prevented');
                        };
                        await render('1');
                """ + scenario + """
                        results.push(calls.join(','));
                    }
                    return results.join('|');
                })()
                """;
        return PolyglotPromises.await(JSUtil.execute(script)).toString();
    }

    @Test
    void reorderingBetweenMouseDownAndClickDiscardsOnlyThatClick() throws ScriptException {
        assertThat(run("""
                down();
                await render('2');
                await click();
                down();
                await click();
                """)).isEqualTo("open:2|open:2|open:2");
    }

    @Test
    void unchangedBindingsSurviveRefreshButChangedActionsAndMutatedParametersDoNot() throws ScriptException {
        assertThat(run("""
                down();
                await render('1');
                await click();
                down();
                handler.action = 'delete';
                await click();
                down();
                handler.actionParameters.gameId = '2';
                await click();
                """)).isEqualTo("open:1|open:1|open:1");
    }

    @Test
    void keyboardAndProgrammaticClicksIgnoreAnAbandonedMousePress() throws ScriptException {
        assertThat(run("""
                await click();
                down();
                await render('2');
                await click(0);
                """)).isEqualTo("open:1,open:2|open:1,open:2|open:1,open:2");
    }
}
