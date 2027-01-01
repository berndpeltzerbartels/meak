/**
 * @class FrontletContainerHandler
 * @extends {TagHandler}
 * @package classes/handler
 * @access public
 * @description This handler is responsible for handling a tag for presenting frontlets.
 * 
 * @property {Frontlets} frontlets
 * @property {FrontletContainers} frontletContainers
 * @property {TagHandlers} tagHandlers
 * @property {FrontletInstance} frontletInstance
 * @property {String} containerId
 * @property {Expression} containerIdExpression
 * @property {Expression} defaultFrontletExpression
 * @property {String} type
 */
class FrontletContainerHandler extends TagHandler {

    /**
     *
     * @param {Element} tag
     * @param {Frontlets} frontlets
     * @param {FrontletContainers} frontletContainers
     */
    constructor(tag, frontlets, frontletContainers, tagHandlers) {
        super(tag);
        this.frontlets = frontlets;
        this.frontletContainers = frontletContainers;
        this.tagHandlers = tagHandlers;
        this.frontletInstance = undefined;
        this.containerId = undefined;
        this.containerIdExpression = this.variableTextContentFromAttribute('container-id');
        this.defaultFrontletExpression = this.variableTextContentFromAttribute('default-frontlet');
        this.type = 'frontlet-container-handler';
        this.scrollToTop = tag.getAttribute('scroll-to-top') === 'true';
        this.buffer = undefined;
        this.frontletParameters = {};
        this.modalParameters = {};
        this.collectingDefaultParameters = false;
        this.defaultFrontletActive = false;
        this.containerRegistered = false;
    }

    /**
     * @public
     * @param {String} name 
     * @param {String} value 
     */
    addParameter(name, value) {
       if (this.collectingDefaultParameters) {
           this.frontletParameters[name] = value;
       }
    }

    /**
     * Checks if the response should be handled by a different container.
     * @private
     * @param {ServerResponse} response
     * @returns {boolean}
     */
    shouldDelegateToTargetContainer(response) {
        return response.frontletContainerId &&
               response.frontletContainerId !== this.containerId;
    }

    /**
    * @public
    * @param {ServerResponse} response 
    * @returns {Promise<void>}
    */
    handleActionResponse(response) {
        return PageController.enqueueAction(response, () => this.handleActionResponseNow(response));
    }

    /**
     * @param {ServerResponse} response
     * @param {String} [originFrontletId] frontlet that executed the action when another container delegated the response
     */
    handleActionResponseNow(response, originFrontletId = undefined) {
        if (this.shouldDelegateToTargetContainer(response)) {
            var targetContainer = app.frontletContainers.get(response.frontletContainerId);
            if (targetContainer) {
                return targetContainer.handleActionResponseNow(response, this.currentFrontletId());
            }
            console.warn('Target container not found:', response.frontletContainerId);
        }
        var data = response.data;
        const nextFrontletId = response.nextFrontletId ? app.client.config.getFrontletId(response.nextFrontletId) : undefined;
        const frontletChanges = !!nextFrontletId && nextFrontletId !== this.currentFrontletId();
        if (nextFrontletId && nextFrontletId.startsWith('/') && !app.client.config.frontletAttributes[nextFrontletId]) {
            throw new Error('Frontlet URL ' + nextFrontletId + ' is neither served by this MEAK runtime nor listed '
                + 'by any configured distributed host');
        }
        // The server leaves URLs it cannot resolve locally (remote frontlets) to the browser.
        // Such a target needs its own model and parameter scope even when it is already visible.
        const unresolvedTarget = !!nextFrontletId && nextFrontletId !== response.nextFrontletId;
        // A delegated response from another controller carries no model for this frontlet.
        // If the target is the action's own controller, the server already loaded its AFTER_ACTION model.
        const foreignDelegation = !!nextFrontletId && !!originFrontletId && originFrontletId !== nextFrontletId;
        const reloadTarget = unresolvedTarget || foreignDelegation;
        if (reloadTarget) this.actionScope = {};
        data.load = frontletChanges || reloadTarget ? 'INITIAL' : 'AFTER_ACTION';
        updateStores(response);
        const parentData = this.parentData();
        this.refreshContainerId(parentData);

        // Explicit navigation owns its parameters even when the controller stays the same.
        if (response.frontletNavigation || frontletChanges) {
            this.defaultFrontletActive = false;
        }
        this.frontletParameters = frontletChanges || unresolvedTarget
            ? this.parametersForNewFrontlet(response)
            : mergeObjects(this.frontletParameters, response.frontletParameters);
        if (!this.frontletState) {
            this.frontletState = new FrontletState(app.pageController.resolvedURL, this.frontletParameters, this.modalParameters);
        }
        this.frontletState.frontletParameters = this.frontletParameters;
        this.frontletState.modalParameters = this.modalParameters;

        if (frontletChanges) {
            // Frontlet-Wechsel: Buffer verwenden damit Container nicht kurz leer erscheint
            return this.initBuffer()
                .then(() => this.ensureFrontletBound(nextFrontletId, true))
                .then(() => this.reloadDataAndRefresh(parentData))
                .then(() => this.updatePageMetadata(response))
                .then(() => app.pageController.handleUpdateEventsNow(response.updateEventKeys))
                .then(pageUpdated => this.handleFrontletContainerUpdates(pageUpdated, response.updateEventKeys))
                .then(() => this.commitBuffer());
        } else {
            // Push and action responses travel independently. If a push overtook the
            // action, neither snapshot is guaranteed newer. Read the merged state once.
            const refresh = reloadTarget || (response.actionSource && response.actionSource.refreshed(this))
                ? this.reloadDataAndRefresh(parentData)
                : this.renderFrontletModel(data, parentData, { action: response });
            return refresh
                .then(() => this.updatePageMetadata(response))
                .then(() => app.pageController.handleUpdateEventsNow(response.updateEventKeys))
                .then(pageUpdated => this.handleFrontletContainerUpdates(pageUpdated, response.updateEventKeys));
        }
    }

    /**
     * @public
     * @param {Data} parentData The enclosing template's current model.
     */
    refresh(parentData) {
        this.data = parentData;
        this.refreshContainerId(parentData);

        // Only a default binding follows the template. An explicit navigation owns
        // its parameters, even when it selected the same controller.
        if (this.frontletInstance && !this.defaultFrontletActive) {
            return this.refreshActiveFrontlet(parentData);
        }
        return this.refreshDefaultFrontlet(parentData);
    }

    async refreshDefaultFrontlet(parentData) {
        const previousId = this.currentFrontletId();
        const previousParameters = this.frontletParameters;
        const annotated = app.currentResponse.defaultFrontlets.find(item => item.containerId === this.containerId);
        const url = annotated ? undefined : this.defaultFrontletUrl(parentData);
        const id = annotated ? annotated.frontletId : (url && app.client.config.getFrontletId(url));
        if (!id && !this.frontletInstance) {
            return this.refreshDescendantHandlers(parentData);
        }

        if (id) {
            this.ensureFrontletBound(id);
            this.defaultFrontletActive = true;
        }
        // Local URL and tag parameters override inherited values without mutating the parent.
        this.frontletParameters = mergeObjects(
            id ? parentData.getValue(['frontletParameters']) : previousParameters,
            url ? urlParameters(url) : {}
        );
        await this.refreshContainerParameterHandlers(parentData);
        const changed = previousId !== this.currentFrontletId()
                || !this.sameParameters(previousParameters, this.frontletParameters);
        if (changed) {
            this.actionScope = {};
        }
        return this.refreshActiveFrontlet(parentData, changed);
    }

    refreshActiveFrontlet(parentData, changed = false) {
        const state = new FrontletState(app.pageController.resolvedURL, this.frontletParameters, this.modalParameters);
        if (!changed && this.frontletState) {
            state.data = this.frontletState.data;
        }
        this.frontletState = state;
        if (state.data && parentData.load === 'AFTER_ACTION') {
            state.data.load = parentData.load;
            return this.renderFrontletModel(state.data, parentData);
        }
        // Keep the current content visible until the frontlet's own data arrives.
        return this.reloadDataAndRefresh(parentData);
    }

    sameParameters(left, right) {
        left = left || {};
        right = right || {};
        var leftKeys = Object.keys(left);
        var rightKeys = Object.keys(right);
        if (leftKeys.length !== rightKeys.length) {
            return false;
        }
        for (var key of leftKeys) {
            if (!right.hasOwnProperty(key)) {
                return false;
            }
            if (String(left[key]) !== String(right[key])) {
                return false;
            }
        }
        return true;
    }

    async refreshContainerParameterHandlers(data) {
        const parameters = this.descendantHandlers.filter(handler => handler.type === 'parameter-handler');
        this.collectingDefaultParameters = true;
        try {
            await Promise.all(parameters.map(handler => handler.refresh(data)));
        } finally {
            this.collectingDefaultParameters = false;
        }
    }

    refreshForUpdateEvent() {
        this.eventRefresh = {};
        // An action can trigger this refresh without going through the SSE connector.
        return this.reloadDataAndRefresh(this.parentData(), true);
    }

    /**
     * @public
     * @param {string} frontletId
     * @param {FrontletState} frontletState
     * @returns {Promise<void>}
     */
    showFrontlet(frontletId, frontletState) {
        // Explicit navigation can reuse the same pooled instance, even for A -> B -> A.
        this.actionScope = {};
        this.frontletState = frontletState;
        this.frontletParameters = frontletState.frontletParameters || {};
        this.modalParameters = frontletState.modalParameters || {};
        this.defaultFrontletActive = false;
        this.ensureFrontletBound(frontletId, true);
        return this.reloadDataAndRefresh(this.parentData());
    }

    dispose() {
        this.actionScope = {};
        if (this.containerRegistered) {
            this.frontletContainers.removeContainer(this.tag, this.containerId);
            this.containerRegistered = false;
        }
        const instance = this.frontletInstance;
        if (instance) {
            // The pool retains the reusable frontlet, not the surrounding dialog.
            this.removeDescendantHandler(instance.rootHandler);
            if (instance.root.parentNode === this.tag) this.tag.removeChild(instance.root);
            instance.dispose();
            this.frontletInstance = undefined;
        }
    }

    changesFrontlet(frontletId) {
        return frontletId && frontletId !== this.currentFrontletId();
    }
    /**
     * @public
     * @returns {Promise<void>}
     */
    initBuffer() {
        return new Promise((resolve, _) => {
            // Keep the current frontlet visible while the next one is built off-DOM.
            // commitBuffer() performs the visible replacement only after refresh finished.
            this.buffer = document.createDocumentFragment();
            resolve();
        });
    }

    /**
     * @public
     * @returns {Promise<void>}
     */
    commitBuffer() {
        return new Promise((resolve, _) => {
            while (this.tag.firstChild) {
                this.tag.removeChild(this.tag.firstChild);
            }
            while (this.buffer.firstChild) {
                this.tag.appendChild(this.buffer.firstChild);
            }
            this.buffer = undefined;
            resolve();
        });
    }


    currentFrontletId() {
        return this.frontletInstance ? this.frontletInstance.frontlet.id : undefined;
    }

    currentParameters() {
        return this.frontletParameters;
    }


    /**
     * @private
     * @param {Data} parentData
     */
    refreshContainerId(parentData) {
        if (this.containerIdExpression) {
            var containerId = this.containerIdExpression.evaluate(parentData);
            if (this.containerId) {
                this.frontletContainers.updateContainerId(this.containerId, containerId);
            } else {
                this.frontletContainers.addContainer(this.tag, containerId);
            }
            this.containerId = containerId;
            this.containerRegistered = true;
        } else if (!this.containerRegistered) {
            this.frontletContainers.addContainer(this.tag);
            this.containerRegistered = true;
        }
    }

    defaultFrontletUrl(parentData) {
        return this.defaultFrontletExpression ? this.defaultFrontletExpression.evaluate(parentData) : undefined;
    }

    /**
     * @private
     * @param {string} frontletId
     * @param {boolean} shouldScroll - whether to scroll after binding frontlet
     */
    ensureFrontletBound(frontletId, shouldScroll) {
        if (shouldScroll === undefined) {
            shouldScroll = false;
        }
        if (this.frontletInstance) {
            if (this.frontletInstance.frontlet.id == frontletId) {
                return;
            } else {
                var parent = this.frontletInstance.root.parentNode;
                // During a buffered switch the old root stays in the visible container
                // until commitBuffer(); only roots already attached to the buffer are removed here.
                if (parent == this.buffer || (!this.buffer && parent == this.tag)) {
                    parent.removeChild(this.frontletInstance.root);
                }
                this.removeDescendantHandler(this.frontletInstance.rootHandler);
                this.frontletInstance.dispose();
            }
        }
        this.actionScope = {};
        this.frontletInstance = assertNotNull(this.frontlets.getFrontletInstance(frontletId), 'no such frontlet: ' + frontletId);
        this.frontletInstance.containerHandler = this;
        var frontletRoot = assertNotNull(this.frontletInstance.root, 'no frontlet root: ' + frontletId);
        var target = this.buffer ? this.buffer : this.tag;
        target.appendChild(frontletRoot);
        this.lastModelLoadGeneration = typeof app !== 'undefined' ? app.frontletLoadGeneration : undefined;
        var frontletHandler = assertNotNull(this.frontletInstance.rootHandler, 'no frontlet handler: ' + frontletId);
        if (shouldScroll && this.scrollToTop) {
            window.scrollTo(0, 0);
        }
        this.addDescendantHandler(frontletHandler);
    }

    parametersForNewFrontlet(response) {
        // A frontlet switch starts a new parameter scope. Parameters declared on the
        // container belong only to its default frontlet; reusing them here would let
        // stale default values override the explicitly opened frontlet.
        return mergeObjects(response.frontletParameters, urlParameters(response.nextFrontletId));
    }

    /**
     * @private
     * @param {ServerResponse} response
     */
    updatePageMetadata(response) {
        if (response.annotatedTitle) {
            app.pageController.setTitle(response.annotatedTitle);
        }
        return response;
    }

    /**
     * @private
     * @param {boolean} pageUpdated
     * @param {Array} updateEventKeys
     * @returns {Promise<void>}
     */
    handleFrontletContainerUpdates(pageUpdated, updateEventKeys) {
        if (pageUpdated) {
            return Promise.resolve();
        }
        return app.frontletContainers.handleUpdateEventsNow(updateEventKeys);
    }

    // A model load and an action both produce the current frontlet model.
    // Only the model and its parent survive the render, not submitted form values.
    async renderFrontletModel(data, parentData, { action, eventRefresh = false } = {}) {
        data.parentData = parentData;
        data.setContextValue(['frontletParameters'], this.frontletParameters);
        data.setContextValue(['modalParameters'], this.modalParameters);
        this.frontletState.data = data;
        data.frontletEventRefresh = eventRefresh;
        if (action) {
            data.actionFormData = action.formData;
            data.actionFormDataKeys = action.returnedFormDataKeys;
        }
        try {
            await this.refreshDescendantHandlers(data);
            return data;
        } finally {
            data.frontletEventRefresh = false;
            delete data.actionFormData;
            delete data.actionFormDataKeys;
        }
    }

    /**
     * @private
     * @param {Data} data
     * @returns {Data}
     */
    mergeParameters(data) {
        this.frontletParameters = mergeObjects(this.frontletParameters, data.getValue(['frontletParameters']));
        this.modalParameters = mergeObjects(this.modalParameters, data.getValue(['modalParameters']));
        this.frontletState.frontletParameters = this.frontletParameters;
        this.frontletState.modalParameters = this.modalParameters;
        return data;
    }

    /**
     * @private
     */
    reloadDataAndRefresh(parentData, eventRefresh = false) {
        return this.doLoad(parentData, eventRefresh);
    }

    doLoad(parentData, eventRefresh = false) {
        if (this.frontletInstance) {
            this.lastModelLoadGeneration = app.frontletLoadGeneration;
            return app.client.loadFrontletData(this.frontletInstance, this.frontletState, this)
                .then(response => this.updatePageMetadata(response))
                .then(response => {
                    updateStores(response);
                    return response;
                })
                .then(response => this.enrichResponseDataWithUrlInfo(response))
                .then(data => this.mergeParameters(data))
                .then(data => this.renderFrontletModel(data, parentData, { eventRefresh }))
                .catch(e => reportError(e));
        }
        return Promise.resolve();
    }

    /**
     * Enriches response data with current URL information.
     * @private
     * @param {ServerResponse} response
     * @returns {Data}
     */
    enrichResponseDataWithUrlInfo(response) {
        const data = response.data;
        if (this.frontletState && this.frontletState.resolvedURL) {
            const url = this.frontletState.resolvedURL.url;
            const pathname = url.split('?')[0]; // Remove query string
            data.setContextValue(['url'], url);
            data.setContextValue(['pathname'], pathname);
            data.setContextValue(['queryParams'], this.frontletState.resolvedURL.urlParameters);
        }
        return data;
    }

    /**
     * @private
     * @returns {Data}
     */
    parentData() {
        // refresh() receives the exact enclosing scope, including a surrounding
        // frontlet or repeat row. A standalone modal has no enclosing template.
        return this.data || app.pageController.getData();
    }
}
