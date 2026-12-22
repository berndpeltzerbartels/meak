package dev.meak.js;

import dev.meak.context.PolyglotPromises;
import dev.meak.test.js.JSUtil;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;

import static dev.meak.js.JavascriptSource.CLASSES;
import static dev.meak.js.JavascriptSource.FUNCTIONS;
import static org.assertj.core.api.Assertions.assertThat;

class FormHandlerValidationMessageTest {

    @Test
    void globalMessagesRequireABoundForm() throws ScriptException {
        var script = Javascript.getScript(CLASSES, FUNCTIONS) + """
                var summary = Object.create(GlobalMessageTagHandler.prototype);
                var diagnostic = '';
                try {
                    summary.refresh({});
                } catch (error) {
                    diagnostic = error.message;
                }
                diagnostic;
                """;
        assertThat(JSUtil.execute(script).asString()).contains("<m:global-messages/>", "one form", "<m:form binding=", "<form m:binding=");
    }

    @Test
    void formBindingCannotInjectFrontletParameters() throws ScriptException {
        var script = Javascript.getScript(CLASSES, FUNCTIONS) + """
                var handler = Object.create(FormHandler.prototype);
                handler.bindingExpression = {evaluate: () => 'customer?id=99'};
                var diagnostic = '';
                try {
                    handler.refresh(new Data({}));
                } catch (error) {
                    diagnostic = error.message;
                }
                diagnostic;
                """;
        assertThat(JSUtil.execute(script).asString()).contains("customer?id=99", "@FormData", "m:parameter");
    }


    @Test
    void submitClearsPreviousValidationMessagesBeforeSendingAction() throws ScriptException {
        var script = Javascript.getScript(CLASSES, FUNCTIONS) + """
                var events = [];
                var formHandler = Object.create(FormHandler.prototype);
                formHandler.binding = 'customer';
                formHandler.frontletParameters = {};
                formHandler.fileInputHandlers = [];
                formHandler.formData = function() {
                    events.push('formData');
                    return {};
                };
                formHandler.frontletId = function() {
                    return null;
                };
                formHandler.targetContainerHandler = function() {
                    return null;
                };
                formHandler.handleActionResponse = function() {
                    events.push('response');
                };
                formHandler.globalMessageHandlers = [{
                    reset() {
                        events.push('global-reset');
                    }
                }];
                formHandler.messageHandlers = {
                    '/customer/name': [{
                        reset() {
                            events.push('field-reset');
                        }
                    }]
                };
                formHandler.client = {
                    formAction() {
                        events.push('formAction');
                        return {
                            then(callback) {
                                callback({ validatorMessages: new ValidatorMessages(), actionProcessing: 'NONE' });
                            }
                        };
                    }
                };
                var app = { pageController: { resolvedURL: {} } };
                formHandler.submit('save');
                events.join(',');
                """;

        var result = JSUtil.execute(script).asString();

        assertThat(result).isEqualTo("global-reset,field-reset,formData,formAction,response");
    }

    @Test
    void refreshClearsPreviousValidationMessagesBeforeRebinding() throws ScriptException {
        var script = Javascript.getScript(CLASSES, FUNCTIONS) + """
                var events = [];
                var formHandler = Object.create(FormHandler.prototype);
                formHandler.bindingExpression = {
                    evaluate() {
                        events.push('binding');
                        return 'step';
                    }
                };
                formHandler.globalMessageHandlers = [{
                    reset() {
                        events.push('global-reset');
                    }
                }];
                formHandler.messageHandlers = {
                    '/step/name': [{
                        reset() {
                            events.push('field-reset');
                        }
                    }]
                };
                formHandler.clearMessageHandlers = FormHandler.prototype.clearMessageHandlers;
                formHandler.resetMessageHandlers = FormHandler.prototype.resetMessageHandlers;
                formHandler.refreshDescendantHandlers = function() {
                    events.push('descendants');
                    return Promise.resolve();
                };
                formHandler.actionFormData = function() {
                    return {};
                };
                formHandler.refreshFormData = function() {
                    events.push('formData');
                    return Promise.resolve();
                };
                var data = {
                    getValue() {
                        return undefined;
                    }
                };
                formHandler.refresh(data).then(() => events.join(','));
                """;

        var result = PolyglotPromises.await(JSUtil.execute(script));

        assertThat(result.toString()).isEqualTo("binding,global-reset,field-reset,descendants,formData");
    }
}
