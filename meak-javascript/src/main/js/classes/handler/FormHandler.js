
class FormHandler extends TagHandler {

    /**
     * 
     * @param {Element} formTag 
     * @param {HttpClient} client 
     */
    constructor(formTag, client) {
        super(formTag)
        this.type = 'form-handler';
        this.client = client;
        this.formElementHandlers = {};
        this.fileInputHandlers = [];
        this.globalMessageHandlers = [];
        this.messageHandlers = {};
        this.changeActionEdits = undefined;
        this.actionOnChangeQueued = false;
        if (!formTag.getAttribute('m:binding')) {
            throw new Error('form has no binding: ' + this.tag);
        }
        this.bindingExpression = new TextContentParser(formTag.getAttribute('m:binding')).parse();
        this.actionOnChangeExpression = formTag.getAttribute('m:onchange-action')
            ? new TextContentParser(formTag.getAttribute('m:onchange-action')).parse()
            : null;
        formTag.addEventListener('submit', event => Promise.resolve(this.onSubmit(event)).catch(error => handleError(error)));
    }

    submit(action, actionParameters = {}) {
        var resolvedUrl = app.pageController.resolvedURL;
        const container = this.targetContainerHandler();
        const actionSource = PageController.actionSource(container);
        this.resetMessageHandlers();
        return this.client.formAction(resolvedUrl, this.frontletId(), this.formData(), action, this.binding,
            this.frontletParameters || {}, this.modalParameters || {}, actionParameters, this.uploads())
            .then(response => {
                response.actionSource = actionSource;
                return this.handleActionResponse(response, container);
            });
    }

    onSubmit(event) {
        event.preventDefault();
        const submitter = event.submitter || this.findDefaultSubmitter(this.tag);
        if (!submitter) {
            return Promise.resolve();
        }
        const handler = app.tagHandlers.getHandler(submitter);
        if (handler && handler.action) {
            return this.submit(handler.action, handler.actionParameters || {});
        }
        const action = submitter.getAttribute('m:action');
        if (action) {
            return this.submit(action);
        }
        return Promise.resolve();
    }

    findDefaultSubmitter(element) {
        for (const child of nodeListToArray(element.childNodes)) {
            if (!isElement(child)) {
                continue;
            }
            if (this.isSubmitter(child)) {
                return child;
            }
            const nested = this.findDefaultSubmitter(child);
            if (nested) {
                return nested;
            }
        }
        return null;
    }

    isSubmitter(element) {
        if (!element.getAttribute('m:action')) {
            return false;
        }
        const tagName = element.localName;
        return tagName === 'button' || tagName === 'input';
    }

    formData() {
        const data = {};
        for (const key of Object.keys(this.formElementHandlers)) {
            const handlers = this.formElementHandlers[key];
            // Sammle alle Werte der Handler für diesen Key
            const values = handlers.map(h => h.getValue()).filter(v => v !== undefined && v !== null);
            // Für Checkboxen: Array, für andere Felder: Einzelwert
            data[key] = (values.length > 1) ? values : (values[0] !== undefined ? values[0] : null);
        }
        return data;
    }

    uploads() {
        const uploads = [];
        for (const handler of this.fileInputHandlers) {
            uploads.push(...handler.getUploads());
        }
        return uploads;
    }

    frontletId() {
        const handler = this.findParentFrontletContainerHandler();
        if (!handler) {
            return null;
        }
        return handler.currentFrontletId();
    }

    targetContainerHandler() {
        var container = this.findParentFrontletContainer();
        return container ? app.tagHandlers.getHandler(container) : null;
    }

    /**
     * @public
     * @override
     * @param {Data} data 
     */
    refresh(data) {
        this.data = data;
        const previousBinding = this.binding;
        this.binding = this.bindingExpression.evaluate(data);
        const eventRefresh = this.binding === previousBinding
            && (data.frontletEventRefresh || app.pageController.pushRefresh);
        if (!eventRefresh || !this.draftFields) this.draftFields = new Set();
        this.actionOnChange = this.actionOnChangeExpression ? this.actionOnChangeExpression.evaluate(data) : null;
        if (this.binding.includes('?')) {
            throw new Error('Invalid form binding "' + this.binding + '". Use the @FormData name alone. '
                + 'Pass action inputs with <m:parameter> on the submit button or frontlet inputs on the opener.');
        }
        var frontletParameters = data.getValue(['frontletParameters']) || {};
        this.frontletParameters = frontletParameters;
        this.modalParameters = data.getValue(['modalParameters']) || {};
        const formBindingKey = this.binding;
        this.formElementHandlers = {};
        this.fileInputHandlers = [];
        data.validationPath = '/' + formBindingKey;
        if (!eventRefresh) this.resetMessageHandlers();
        this.clearMessageHandlers();
        const descendantPromise = this.refreshDescendantHandlers(data);
        const actionFormData = this.actionFormData(data, formBindingKey);
        // An input/change event can arrive while the form model is in flight.
        // Track the whole binding so radio and checkbox groups stay consistent.
        // An earlier change action can refresh this form before the next change is submitted.
        // Keep newer input while still loading the other values from the reply.
        const previousEdits = this.pendingModelEdits;
        const edits = this.pendingModelEdits = new Set(this.changeActionEdits);
        if (this.actionOnChangeQueued && previousEdits) {
            previousEdits.forEach(binding => edits.add(binding));
        }
        this.draftFields.forEach(binding => edits.add(binding));
        const formDataPromise = actionFormData !== undefined
            ? Promise.resolve(this.applyModel(new Data(actionFormData || {}), edits))
            : this.client.loadFormData(app.pageController.resolvedURL, this.frontletId(), formBindingKey, frontletParameters, this.modalParameters, this.formDataLoad(data))
                .then(response => {
                    if (this.pendingModelEdits === edits) {
                        this.applyModel(this.subData(response, formBindingKey), edits);
                        if (!eventRefresh && response.validatorMessages && !response.validatorMessages.isEmpty()) {
                            this.refreshValidatorMessages(response.validatorMessages);
                        }
                    }
                });
        return Promise.all([descendantPromise, formDataPromise]).finally(() => {
            if (this.pendingModelEdits === edits) this.pendingModelEdits = undefined;
            this.runQueuedActionOnChange();
        });
    }

    applyModel(model, edits) {
        this.applyingModel = true;
        try {
            this.refreshFormData(model, edits);
        } finally {
            this.applyingModel = false;
        }
    }

    formDataLoad(data) {
        return data.load || 'INITIAL';
    }

    actionFormData(data, formBindingKey) {
        if (!data.actionFormDataKeys || !data.actionFormDataKeys.includes(formBindingKey) || !data.actionFormData) {
            return undefined;
        }
        return data.actionFormData.getValue([formBindingKey]);
    }

    /**
     * Creates a new Data object for embedded for elements from the response
     * @param {ServerResponse} response 
     * @returns 
     */
    subData(response, formBindingKey) {
        var values = response.formData.getValue([formBindingKey]) || {};
        return new Data(values);
    }

    /**
     * 
     * @param {TagHandler} handler 
     * @param {String} binding
     */
    onElementHandlerRefreshed(handler, binding) {
        if (!this.formElementHandlers[binding]) {
            this.formElementHandlers[binding] = [];
        }
        this.formElementHandlers[binding].push(handler);
    }

    onFormValueChanges(handler, eventType) {
        if (this.applyingModel) return;
        if (this.draftFields && handler.binding) this.draftFields.add(handler.binding);
        if (this.pendingModelEdits && handler.binding) this.pendingModelEdits.add(handler.binding);
        if (this.changeActionEdits && handler.binding) this.changeActionEdits.add(handler.binding);
        handler.errorBinding && this.resetMessageHandlers(handler.errorBinding);
        if (eventType === 'change') {
            this.runActionOnChange();
        }
    }

    /**
     * Submits the form with the action from m:onchange-action after a field change.
     * A change during a form refresh or a running change action is queued and submitted once afterwards,
     * so the action always receives the latest field values.
     * @private
     * @returns {Promise}
     */
    runActionOnChange() {
        if (!this.actionOnChange) {
            return Promise.resolve();
        }
        if (this.pendingModelEdits || this.changeActionEdits) {
            this.actionOnChangeQueued = true;
            return Promise.resolve();
        }
        this.actionOnChangeQueued = false;
        this.changeActionEdits = new Set();
        return this.submit(this.actionOnChange)
            .catch(error => handleError(error))
            .finally(() => {
                this.changeActionEdits = undefined;
                this.runQueuedActionOnChange();
            });
    }

    /**
     * @private
     */
    runQueuedActionOnChange() {
        if (this.actionOnChangeQueued && !this.pendingModelEdits && !this.changeActionEdits) {
            this.runActionOnChange();
        }
    }

    onMessageHandlerRefreshed(handler, binding) {
        if (!this.messageHandlers[binding]) {
            this.messageHandlers[binding] = [];
        }
        this.messageHandlers[binding].push(handler);
    }


    onGlobalMessageHandlerRefreshed(handler) {
        this.globalMessageHandlers.push(handler);
    }

    /**
     * @private
     * @param {ServerResponse} response 
     * @param {FrontletContainerHandler} targetContainerHandler
     */
    handleActionResponse(response, targetContainerHandler) {
        if (response.redirectUrl) {
            // forward() can enqueue navigation itself. Release the queue before awaiting it.
            return PageController.enqueueAction(response, () => {
                updateStores(response);
                return true;
            }).then(active => active ? this.client.forward(response.redirectUrl) : undefined);
        }
        return PageController.enqueueAction(response, () => this.handleFormResponseNow(response, targetContainerHandler));
    }

    handleFormResponseNow(response, targetContainerHandler) {
        this.refreshValidatorMessages(response.validatorMessages);
        if (!response.validatorMessages.isEmpty()) {
            return Promise.resolve();
        }
        if (this.draftFields) this.draftFields.clear();
        switch (response.actionProcessing) {
            case 'NONE':
                return Promise.resolve();
            case 'PAGE':
                return app.pageController.handleActionResponseNow(response);
            case 'FRONTLET':
                if (targetContainerHandler) {
                    return targetContainerHandler.handleActionResponseNow(response);
                }
                return Promise.resolve();
            case 'MODAL':
                return app.modals.handleActionResponseNow(response, targetContainerHandler);
            default:
                throw new Error('Unknown action processing type: ' + response.actionProcessing);
        }

    }


    refreshValidatorMessages(validatorMessages) {
        for (var binding of Object.keys(validatorMessages.messages)) {
            if (this.messageHandlers[binding]) {
                for (var handler of this.messageHandlers[binding]) {
                    handler.refreshValidatorMessages(validatorMessages);
                }
            }
        }
        if (this.globalMessageHandlers.length === 0) {
            app.messageHandler.showValidationToast(validatorMessages);
            return;
        }
        for (var handler of this.globalMessageHandlers) {
            handler.refreshValidatorMessages(validatorMessages);
        }
    }

    /**
    * Clears all message handlers.
    * @private
    */
    clearMessageHandlers() {
        this.globalMessageHandlers = [];
        this.messageHandlers = {};
    }

    resetMessageHandlers(binding) {
        this.globalMessageHandlers.forEach(handler => handler.reset());
        if (!binding || !this.messageHandlers[binding]) {
            if (!binding) {
                for (const handlers of Object.values(this.messageHandlers)) {
                    handlers.forEach(handler => handler.reset());
                }
            }
            return;
        }
        this.messageHandlers[binding].forEach(handler => handler.reset());
    }
}
