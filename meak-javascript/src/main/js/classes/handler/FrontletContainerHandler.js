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
        this.defaultFrontletExpression = this.variableTextContentFromAttribute('default-frontlet')
                || this.variableTextContentFromAttribute('default-frontlet');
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
        data.actionFormData = response.formData;
        data.actionFormDataKeys = response.returnedFormDataKeys;
        updateStores(response);
        this.refreshContainerId(data);

        this.frontletParameters = frontletChanges || unresolvedTarget
            ? this.parametersForNewFrontlet(response)
            : mergeObjects(this.frontletParameters, response.frontletParameters);
        if (!this.frontletState) {
            this.frontletState = new FrontletState(app.pageController.resolvedURL, this.frontletParameters, this.modalParameters);
        }
        this.frontletState.frontletParameters = this.frontletParameters;
        this.frontletState.modalParameters = this.modalParameters;
        data.setContextValue(['frontletParameters'], this.frontletParameters);
        data.setContextValue(['modalParameters'], this.modalParameters);

        if (frontletChanges) {
            // Frontlet-Wechsel: Buffer verwenden damit Container nicht kurz leer erscheint
            const parentData = this.parentData() || data;
            return this.initBuffer()
                .then(() => this.bindNextFrontletIfNeeded(nextFrontletId))
                .then(() => this.reloadDataAndRefresh(parentData))
                .then(() => this.updatePageMetadata(response))
                .then(() => app.pageController.handleUpdateEventsNow(response.updateEventKeys))
                .then(pageUpdated => this.handleFrontletContainerUpdates(pageUpdated, response.updateEventKeys))
                .then(() => this.commitBuffer());
        } else {
            // Push and action responses travel independently. If a push overtook the
            // action, neither snapshot is guaranteed newer. Read the merged state once.
            const refresh = reloadTarget || (response.actionSource && response.actionSource.refreshed(this))
                ? this.reloadDataAndRefresh(this.parentData() || data)
                : this.refreshDescendantHandlers(data);
            return refresh
                .then(() => this.updatePageMetadata(response))
                .then(() => app.pageController.handleUpdateEventsNow(response.updateEventKeys))
                .then(pageUpdated => this.handleFrontletContainerUpdates(pageUpdated, response.updateEventKeys));
        }
    }

    /**
     * @public
     * @param {Data} data
     */
    refresh(data) {
        this.data = data;
        const hasBoundFrontlet = !!this.frontletInstance;
        const currentFrontletParameters = this.frontletParameters || {};
        const currentModalParameters = this.modalParameters || {};
        this.frontletParameters = {};
        this.modalParameters = currentModalParameters;
        this.refreshContainerId(data);
        if (this.isInitialDefaultFrontletLoad()) {
            return this.refreshInitialDefaultFrontlet(data);
        }
        if (!this.bindByFrontletAnnotation()) {
            this.bindFrontletInitial(data);
        }
        if (hasBoundFrontlet && this.defaultFrontletActive) {
            return this.refreshBoundDefaultFrontlet(data, currentFrontletParameters);
        }
        this.frontletParameters = this.parametersForRefresh(hasBoundFrontlet, currentFrontletParameters, data);
        var currentFrontletData = this.frontletState ? this.frontletState.data : undefined;
        this.frontletState = new FrontletState(app.pageController.resolvedURL, this.frontletParameters, this.modalParameters);
        this.frontletState.data = currentFrontletData;
        data.setContextValue(['frontletParameters'], this.frontletParameters);
        data.setContextValue(['modalParameters'], this.modalParameters);
        if (this.frontletInstance && this.isAfterActionRefresh(data)) {
            return this.refreshContainerParameterHandlers(data)
                .then(() => this.refreshCurrentFrontletWithParentData(data));
        }
        const descendantPromise = this.refreshDescendantHandlers(data); // m:parameter tags will call addParameter
        var promises = [];
        if (this.frontletInstance) {
            promises.push(this.reloadDataAndRefresh(data));
        }
        return Promise.all(promises.concat([descendantPromise]));
    }

    refreshBoundDefaultFrontlet(data, currentFrontletParameters) {
        var previousFrontletId = this.currentFrontletId();
        var previousFrontletParameters = currentFrontletParameters || {};
        var defaultFrontletUrl = this.defaultFrontletUrl(data);
        if (defaultFrontletUrl) {
            this.ensureFrontletBound(app.client.config.getFrontletId(defaultFrontletUrl));
            this.frontletParameters = urlParameters(defaultFrontletUrl);
        } else {
            this.frontletParameters = currentFrontletParameters;
        }
        return this.refreshContainerParameterHandlers(data)
            .then(() => {
                // A default frontlet can receive parameters both from the default-frontlet
                // URL and from child m:parameter tags. Both must be evaluated before
                // the model request, especially when a modal reloads the opening frontlet.
                var currentFrontletData = this.frontletState ? this.frontletState.data : undefined;
                this.frontletState = new FrontletState(app.pageController.resolvedURL, this.frontletParameters, this.modalParameters);
                this.frontletState.data = currentFrontletData;
                data.setContextValue(['frontletParameters'], this.frontletParameters);
                data.setContextValue(['modalParameters'], this.modalParameters);
                if (!this.frontletInstance) {
                    return Promise.resolve();
                }
                var frontletChanged = previousFrontletId !== this.currentFrontletId();
                var parametersChanged = !this.sameParameters(previousFrontletParameters, this.frontletParameters);
                if (parametersChanged) this.actionScope = {};
                if (this.isAfterActionRefresh(data) && !frontletChanged && !parametersChanged) {
                    return this.refreshCurrentFrontletWithParentData(data);
                }
                return this.reloadDataAndRefresh(data);
            });
    }

    isAfterActionRefresh(data) {
        return data && data.load === 'AFTER_ACTION';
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

    refreshCurrentFrontletWithParentData(parentData) {
        if (!this.frontletState || !this.frontletState.data || !this.frontletInstance) {
            return this.reloadDataAndRefresh(parentData);
        }
        var data = this.frontletState.data;
        data.parentData = parentData;
        data.load = parentData.load || 'INITIAL';
        data.setContextValue(['frontletParameters'], this.frontletParameters);
        data.setContextValue(['modalParameters'], this.modalParameters);
        return this.frontletInstance.rootHandler.refresh(data);
    }

    isInitialDefaultFrontletLoad() {
        return !!this.defaultFrontletExpression && !this.frontletInstance;
    }

    parametersForRefresh(hasBoundFrontlet, currentFrontletParameters, data) {
        if (hasBoundFrontlet) {
            // Explicitly opened frontlets own their parameter scope. Reusing parent
            // parameters here would overwrite link/action parameters on every refresh.
            return currentFrontletParameters;
        }
        return mergeObjects(this.frontletParameters, data.getValue(['frontletParameters']));
    }

    refreshInitialDefaultFrontlet(data) {
        this.frontletParameters = mergeObjects(this.frontletParameters, data.getValue(['frontletParameters']));
        if (!this.bindByFrontletAnnotation()) {
            this.bindFrontletInitial(data);
        }
        return this.refreshContainerParameterHandlers(data)
            .then(() => {
                // The default frontlet is already bound, but its first model request has
                // not happened yet. Container-level parameters must now override any
                // inherited page/frontlet parameters, otherwise two default containers on
                // the same page can accidentally reuse each other's parameter values.
                this.frontletState = new FrontletState(app.pageController.resolvedURL, this.frontletParameters, this.modalParameters);
                data.setContextValue(['frontletParameters'], this.frontletParameters);
                data.setContextValue(['modalParameters'], this.modalParameters);
                return this.frontletInstance ? this.reloadDataAndRefresh(data) : Promise.resolve();
            });
    }

    refreshContainerParameterHandlers(data) {
        // Container-level <m:parameter> tags configure only the default frontlet.
        // Once a different frontlet is opened explicitly, these values must no
        // longer be applied to the container. Otherwise stale default parameters can
        // override the parameters of the newly opened frontlet.
        var parameterHandlers = this.descendantHandlers.filter(handler => handler.type === 'parameter-handler');
        this.collectingDefaultParameters = true;
        return Promise.all(parameterHandlers.map(handler => handler.refresh(data)))
            .finally(() => this.collectingDefaultParameters = false);
    }

    refreshForUpdateEvent() {
        this.eventRefresh = {};
        // An action can trigger this refresh without going through the SSE connector.
        return this.reloadDataAndRefresh(this.parentData() || this.data, true);
    }

    /**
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
        this.frontletState = frontletState;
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

    /**
     * Binds the initial frontlet to this container on first load.
     * @private
     * @param {Data} parentData
     */
    bindFrontletInitial(parentData) {
        if (this.frontletInstance) {
            return; // Already bound, only run once
        }
        this.bindDefaultFrontlet(parentData);
    }

    bindByFrontletAnnotation() {
        var response = app.currentResponse;
        for (var defaultFrontlet of response.defaultFrontlets) {
            if (defaultFrontlet.containerId === this.containerId) {
                this.ensureFrontletBound(defaultFrontlet.frontletId);
                this.frontletState = new FrontletState(app.pageController.resolvedURL, this.frontletParameters, this.modalParameters);
                this.defaultFrontletActive = true;
                return true;
            }
        }
        return false;
    }

    /**
     * Binds the default frontlet specified by m:default-frontlet attribute in HTML.
     * @private
     * @param {Data} parentData
     */
    bindDefaultFrontlet(parentData) {
        if (!this.defaultFrontletExpression) {
            return;
        }

        var frontletUrl = this.defaultFrontletUrl(parentData);
        if (!frontletUrl) {
            return;
        }

        // Extract and merge URL parameters with m:parameter tag parameters
        var frontletParametersInUrl = urlParameters(frontletUrl);
        for (var key of Object.keys(frontletParametersInUrl)) {
            this.frontletParameters[key] = frontletParametersInUrl[key];
        }

        var frontletId = app.client.config.getFrontletId(frontletUrl);
        this.ensureFrontletBound(frontletId);
        this.frontletState = new FrontletState(app.pageController.resolvedURL, this.frontletParameters, this.modalParameters);
        this.defaultFrontletActive = true;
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
    /**
     * @private
     * @param {string} nextFrontletId
     */
    bindNextFrontletIfNeeded(nextFrontletId) {
        if (nextFrontletId) {
            this.defaultFrontletActive = false;
            this.ensureFrontletBound(nextFrontletId, true);
        }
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

    /**
     * @private
     * @param {Data} data
     * @param {Data} parentData
     * @returns {Data}
     */
    attachParentData(data, parentData) {
        data.parentData = parentData;
        return data;
    }

    /**
     * @private
     * @param {Data} data
     * @returns {Data}
     */
    updateFrontletStateData(data) {
        this.frontletState.data = data;
        return data;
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
        data.setContextValue(['frontletParameters'], this.frontletParameters);
        data.setContextValue(['modalParameters'], this.modalParameters);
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
            const response = app.currentResponse;
            this.lastModelLoadGeneration = app.frontletLoadGeneration;
            return app.client.loadFrontletData(this.frontletInstance, this.frontletState, this)
                .then(response => this.updatePageMetadata(response))
                .then(response => {
                    updateStores(response);
                    return response;
                })
                .then(response => this.enrichResponseDataWithUrlInfo(response))
                .then(data => this.attachParentData(data, parentData))
                .then(data => this.updateFrontletStateData(data))
                .then(data => this.mergeParameters(data))
                .then(async data => {
                    data.frontletEventRefresh = eventRefresh;
                    try {
                        await this.refreshDescendantHandlers(data);
                        return data;
                    } finally {
                        data.frontletEventRefresh = false;
                    }
                })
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
        var handler = this;
        var parentDataHandler;
        while (handler) {
            if (handler.getData) {
                parentDataHandler = handler;
                break;
            }
            handler = handler.parentHandler;
        }
        return parentDataHandler ? parentDataHandler.getData() : app.pageController.getData();
    }
}
