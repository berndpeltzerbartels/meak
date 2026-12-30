/**
 * 
 * @typedef PageController
 * @property {HttpClient} client
 * @property {Pages} pages
 * @property {Initializer} initializer
 * @property {URLResolver} urlResolver
 * @property {Page} page
 * @property {HtmlTagHandler} html
 * @property {ClientConfig} config
 * @property {ResolvedURL} resolvedURL
 * 
 * A singleton responsible for placing or replacing
 * subelements of the root-page, our basic html document 
 * never get replaced.
 */
class PageController {

    /**
     * @param {HttpClient} client
     * @param {Pages} pages
     * @param {Initializer} initializer
     * @param {URLResolver} urlResolver
     * @param {TagHandlers} tagHandlers
     */
    constructor(client, pages, initializer, urlResolver, tagHandlers) {
        this.client = client;
        this.pages = pages;
        this.initializer = initializer;
        this.urlResolver = urlResolver;
        this.htmlTagHandler = new HtmlTagHandler(tagHandlers);
        this.page = undefined;
        this.resolvedURL = undefined;
        this.config = undefined;
    }

    /**
     * Enqueues a render task on the global render queue so that concurrent render
     * operations (page refresh, frontlet refresh, push events) never overlap.
     * @param {function(): Promise} task
     * @returns {Promise}
     */
    static enqueue(task) {
        // The previous caller received its own failure. A failed request must not block later renders.
        app.renderQueue = app.renderQueue
            .then(() => task(), () => task())
            .catch(error => handleError(error));
        return app.renderQueue;
    }

    /**
     * @public
     * @returns {Promise<void>}
     */
    initBuffer() {
        return this.htmlTagHandler.bodyTagHandler.initBuffer();
    }

    /**
     * @public
     * @returns {Promise<void>}
     */
    commitBuffer() {
        return this.htmlTagHandler.bodyTagHandler.commitBuffer();
    }

    /**
     * Should be used in case of the source 
     * of the action has no parent frontlet-container
     * and invoker has no data.
     * 
     * @see ActionLinkHandler
     * 
     * @public
     * @param {String} action
     * @param {Object} actionParameters
     * @returns {Promise<void>}
     */
    submitPageLinkAction(action, actionParameters) {
        return this.client.pageLinkAction(this.resolvedURL, action, actionParameters)
            .then(response => this.handleActionResponse(response));
    }

    /**
   * Should be used in case of the source 
   * of the action has no parent frontlet-container
   * and invoker has data.
   * 
   * @see FormHandler
   * 
   * @public
   * @param {String} action
   * @param {Data} formData
   * @returns {Promise<void>}
   */
    submitFormAction(action, formData) {
        return this.client.pageAction(this.resolvedURL, formData, action, {})
            .then(response => this.handleActionResponse(response))
            .catch(error => handleError(error));
    }

    /**
     * Handles the server response after submitting an action.
     * 
     * @public
     * @param {ServerResponse} response
     * @returns {Promise<void>}
     */
    handleActionResponse(response) {
        return PageController.enqueueAction(response, () => this.handleActionResponseNow(response));
    }

    static actionSource(container) {
        if (!container) return undefined;
        const scope = container.actionScope;
        const refresh = container.eventRefresh;
        return {
            isActive: () => container.actionScope === scope,
            refreshed: target => target === container && container.eventRefresh !== refresh
        };
    }

    static enqueueAction(response, task) {
        return PageController.enqueue(() => {
            // Different path variables can select a different object on the same controller.
            if (response.sourceURL && response.sourceURL !== app.pageController.resolvedURL) return;
            if (response.actionSource && !response.actionSource.isActive()) return;
            return task();
        });
    }

    handleActionResponseNow(response) {
        const replaced = this.applyNavigation(response);
        if (response.status === 204) return replaced;
        updateStores(response);
        var data = response.data;
        data.load = replaced ? 'INITIAL' : 'AFTER_ACTION';
        data.actionFormData = response.formData;
        data.actionFormDataKeys = response.returnedFormDataKeys;
        const pathname = this.resolvedURL.url.split('?')[0];
        data.setContextValue(['pathVariables'], this.resolvedURL.pathVariablesAsMap());
        data.setContextValue(['urlParameters'], this.resolvedURL.urlParameters);
        data.setContextValue(['url'], this.resolvedURL.url);
        data.setContextValue(['pathname'], pathname);
        data.setContextValue(['queryParams'], this.resolvedURL.urlParameters);
        this.page.data = data;
        app.frontletLoadGeneration = (app.frontletLoadGeneration || 0) + 1;
        const frontletLoadGeneration = app.frontletLoadGeneration;

        return this.htmlTagHandler.refresh(this.page.data)
            .then(() => { if (isSet(response.annotatedTitle)) this.setTitle(response.annotatedTitle); })
            .then(() => { if (isSet(response.annotatedAddress)) this.setAddress(response.annotatedAddress); })
            .then(() => this.handleUpdateEventsNow(response.updateEventKeys))
            .then(pageUpdated => pageUpdated ? Promise.resolve() : app.frontletContainers.handleUpdateEventsNow(response.updateEventKeys, frontletLoadGeneration));
    }

    /** 
     * Handles the server response after submitting an action.
     * 
     * @public
     * @param {ServerResponse} response
     * @returns {boolean} true, if page was replaced
     */
    applyNavigation(response) {
        var rv = false;
        if (response.nextURL) {
            var resolvedURL = this.urlResolver.resolve(response.nextURL);
            if (!resolvedURL) {
                throw new Error('no page for ' + response.nextURL);
            }
            this.resolvedURL = resolvedURL;
            if (resolvedURL.page != this.page) {
                app.frontletContainers.deactivateAll();
                this.page = resolvedURL.page;
                this.htmlTagHandler.unbindPage();
                this.htmlTagHandler.bindPage(resolvedURL.page);
                rv = true;
            }
        }
        if (response.status < 300) {
            this.updateHistory(this.resolvedURL, response.annotatedTitle);
        }
        return rv;
    }

     /**
     * @public
     * @param {Array<String>} eventIds
     * @returns {Promise<boolean>}
     */
    handleUpdateEvents(eventIds) {
        // Resolve subscriptions only once the previous action has finished navigating.
        return PageController.enqueue(async () => {
            if (!this.resolvedURL) return false;
            // The navigation queue serializes this whole refresh, including descendant frontlets.
            this.pushRefresh = true;
            try {
                if (await this.handleUpdateEventsNow(eventIds)) return true;
                await app.frontletContainers.handleUpdateEventsNow(eventIds);
                return false;
            } finally {
                this.pushRefresh = false;
            }
        });
    }

    handleUpdateEventsNow(eventIds) {
        if (!this.resolvedURL) {
            return Promise.resolve(false);
        }
        for (const eventId of eventIds) {
            if (this.resolvedURL.page.updateEventKeys.includes(eventId)) {
                return this.handleUpdateEventNow().then(() => true);
            }
        }
        return Promise.resolve(false);
    }

    /**
     * Refreshes the current page after a server-push update event.
     * Does NOT unbind/rebind the page – only fetches new data and re-renders in place.
     * Perform any redirect inside this task. Waiting for another enqueued task here would deadlock.
     * @private
     * @returns {Promise<void>}
     */
    handleUpdateEventNow() {
        const source = this.resolvedURL;
        return this.client.loadPageData(source, { refresh: true }).then(response => {
            if (source !== this.resolvedURL) return;
            updateStores(response);
            if (response.nextURL) {
                const nextResolved = this.urlResolver.resolve(response.nextURL);
                if (nextResolved && nextResolved.normalizedPath !== this.resolvedURL.normalizedPath) {
                    return this.displayPageNow(nextResolved, /* skipHistoryUpdate */ true);
                }
            }

            const data = response.data;
            const pathname = this.resolvedURL.url.split('?')[0];
            data.setContextValue(['pathVariables'], this.resolvedURL.pathVariablesAsMap());
            data.setContextValue(['urlParameters'], this.resolvedURL.urlParameters);
            data.setContextValue(['url'], this.resolvedURL.url);
            data.setContextValue(['pathname'], pathname);
            data.setContextValue(['queryParams'], this.resolvedURL.urlParameters);
            this.page.data = data;

            return this.htmlTagHandler.refresh(data)
                .then(() => { if (response.annotatedTitle) this.setTitle(response.annotatedTitle); })
                .then(() => app.eventPublisher.publish(EventType.BUFFER_COMMITTED));
        });
    }

    getData() {
        return this.page ? this.page.data : undefined;
    }

    /**
     * Displays a page from a given URL.
     * Optionally skips browser history update (used e.g. for popstate navigation).
     * 
     * @param {string} realUrl
     * @param {boolean} [skipHistoryUpdate=false]
     * @returns {Promise<void>}
     */
    /**
   * Displays a page from a given URL.
   * Optionally skips browser history update (used e.g. for popstate navigation).
   *
   * @param {string} realUrl
   * @param {boolean} [skipHistoryUpdate=false]
   * @returns {Promise<void>}
   */
    displayPageForUrl(realUrl, skipHistoryUpdate = false) {
        const resolved = this.urlResolver.resolve(realUrl) || this.welcomePageUrl();
        if (!resolved) {
            throw new Error("Cannot resolve URL: " + realUrl);
        }
        return this.displayPageForResolvedURL(resolved, skipHistoryUpdate)
            .catch(error => handleError(error));
    }

    /**
     *
     * @param {ResolvedURL} resolved
     * @param {boolean} skipHistoryUpdate
     * @returns {Promise<void>}
     */
    displayPageForResolvedURL(resolved, skipHistoryUpdate = false) {
        return PageController.enqueue(() => this.displayPageNow(resolved, skipHistoryUpdate));
    }

    // Redirects already run inside the queue. Enqueuing them again would wait on the current task.
    displayPageNow(resolved, skipHistoryUpdate) {
        if (this.page === resolved.page) return this.refreshResolvedPage(resolved, skipHistoryUpdate);
        app.frontletContainers.deactivateAll();
        return this.client.loadPageData(resolved).then(response => {
            updateStores(response);
            if (response.nextURL) {
                const nextResolved = this.urlResolver.resolve(response.nextURL);
                if (!nextResolved) throw new Error('Cannot resolve redirected URL: ' + response.nextURL);
                if (resolved.normalizedPath !== nextResolved.normalizedPath) {
                    return this.displayPageNow(nextResolved, true);
                }
            }
            this.resolvedURL = resolved;
            this.page = resolved.page;

            const data = response.data;
            const pathname = resolved.url.split('?')[0];
            data.setContextValue(['pathVariables'], this.resolvedURL.pathVariablesAsMap());
            data.setContextValue(['urlParameters'], this.resolvedURL.urlParameters);
            data.setContextValue(['url'], this.resolvedURL.url);
            data.setContextValue(['pathname'], pathname);
            data.setContextValue(['queryParams'], this.resolvedURL.urlParameters);
            this.page.data = data;

            // Bind into the fragment before any controls can accept input.
            return this.initBuffer()
                .then(() => {
                    this.htmlTagHandler.unbindPage();
                    this.htmlTagHandler.bindPage(this.page);
                    return this.htmlTagHandler.refresh(data);
                })
                .then(() => { if (response.annotatedTitle) this.setTitle(response.annotatedTitle); })
                .then(() => this.commitBuffer())
                .then(() => app.eventPublisher.publish(EventType.BUFFER_COMMITTED))
                .then(() => {
                    if (!skipHistoryUpdate && response.status < 300) {
                        this.updateHistory(this.resolvedURL, response.annotatedTitle);
                    }
                    app.eventPublisher.publish(EventType.PAGE_LOADED, { page: this.page, url: this.resolvedURL });
                });
        });
    }

    refreshResolvedPage(resolved, skipHistoryUpdate = false) {
        return this.client.loadPageData(resolved).then(response => {
            updateStores(response);
            if (response.nextURL) {
                const nextResolved = this.urlResolver.resolve(response.nextURL);
                if (nextResolved && nextResolved.normalizedPath !== resolved.normalizedPath) {
                    return this.displayPageNow(nextResolved, true);
                }
            }

            this.resolvedURL = resolved;
            this.page = resolved.page;

            const data = response.data;
            const pathname = resolved.url.split('?')[0];
            data.setContextValue(['pathVariables'], this.resolvedURL.pathVariablesAsMap());
            data.setContextValue(['urlParameters'], this.resolvedURL.urlParameters);
            data.setContextValue(['url'], this.resolvedURL.url);
            data.setContextValue(['pathname'], pathname);
            data.setContextValue(['queryParams'], this.resolvedURL.urlParameters);
            this.page.data = data;

            return this.htmlTagHandler.refresh(data)
                .then(() => { if (response.annotatedTitle) this.setTitle(response.annotatedTitle); })
                .then(() => app.eventPublisher.publish(EventType.BUFFER_COMMITTED))
                .then(() => {
                    if (!skipHistoryUpdate && response.status < 300) {
                        this.updateHistory(this.resolvedURL, response.annotatedTitle);
                    }
                    app.eventPublisher.publish(EventType.PAGE_LOADED, { page: this.page, url: this.resolvedURL });
                });
        });
    }

    /**
     * @public
     * @param {ClientConfig} config
     * @returns {ClientConfig}
     */
    setConfig(config) {
        this.config = config;
        return Promise.resolve(config);
    }

    /**
     * @public
     */
    reset() {
        this.htmlTagHandler.reset();
        this.page = undefined;
        this.resolvedURL = undefined;
        this.config = undefined;
    }



    /**
     * Reloads the current page, possibly following a redirect (e.g. login).
     * Automatically handles change of page and avoids corrupting history.
     * 
     * @returns {Promise<void>}
     */
    refreshCurrentPage() {
        return PageController.enqueue(() => this.resolvedURL && this.handleUpdateEventNow());
    }


    /**
     * @private
     * @returns {ResolvedURL}
     */
    welcomePageUrl() {
        // TODO Validate: Welcome Page must have no path-variables
        var welcomePage = this.pages.getWelcomePage();
        if (!welcomePage) return undefined;
        // normalizedPath works here, because welcome-page never has path-variables
        var path = new Path(new PathElement({ type: 'static', content: welcomePage.normalizedPath }));
        return new ResolvedURL(path, [], {}, welcomePage, path.normalized());
    }

    setTitle(title) {
        this.htmlTagHandler.headTagHandler.setTitle(title);
    }

    /**
     * Updates value displayed in browser's address-input.
     * @param {ResolvedURL} resolvedURL
     * @param {string} annotatedTitle - Optional custom title from @Title annotation
     * @param {string} annotatedTitle - Optional custom title from @Title annotation
     * @private
     */
    updateHistory(resolvedURL, annotatedTitle) {
        var title = annotatedTitle || this.htmlTagHandler.getTitle();
        app.history.appendPage(resolvedURL.url, title);
    }


    setAddress(url) {
      app.history.appendPage(url, this.htmlTagHandler.getTitle());
    }


}
