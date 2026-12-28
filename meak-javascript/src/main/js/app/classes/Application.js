class Application {

    constructor() {
        this.initializers = [];
        this.initializationListeners = [];
        this.messageHandler = window.messageHandler ?  window.messageHandler : new MessageHandler();
        this.eventPublisher = new EventPublisher();
        this.sessionStorage = new SessionStore(this.eventPublisher);
        this.localStorage = new LocalStore(this.eventPublisher);
        this.clientState = new ClientStateStore(this.eventPublisher);
        this.clientId = this.clientId();
        this.httpConnector = new HttpConnector(this.clientId);
        this.httpClient = new HttpClient(this.httpConnector, this.clientId);
        this.httpClient.clientId = this.clientId;
        this.messages = {};
        this.eventConnector = this.createEventConnectorIfSupported(this.clientId);
        this.client = this.httpClient;
        this.domAccessor = new DomAccessor();
        this.pages = new Pages(this.httpClient);
        this.urlResolver = new URLResolver(this.pages);
        this.frontletContainers = new FrontletContainers();
        this.frontlets = new Frontlets(this.httpClient);
        this.tagHandlers = new TagHandlers();
        this.elFunctions = new ELFunctions();
        this.includes = new Includes(this.httpClient);
        this.initializer = new Initializer(this.domAccessor, this.httpClient, this.frontlets, this.includes, this.frontletContainers, this.tagHandlers);
        this.modals = new ModalManager(this.frontlets, this.initializer, this.tagHandlers);
        /** Serializes all render operations (page + frontlet refreshes) so they never overlap. */
        this.renderQueue = Promise.resolve();
        this.frontletLoadGeneration = 0;
        this.pageController = new PageController(this.client, this.pages, this.initializer, this.urlResolver, this.tagHandlers);
        this.history = new PageHistory(this.pageController);
        this.globals = new GlobalStore(this.eventPublisher);
        this.authenticationCheckRunning = false;
        this.lastAuthenticationCheckAt = 0;
        this.authenticationCheckIntervalMs = 5000;
        this.initializing = false;
        this.browserNavigationInProgress = false;
        this.installBrowserNavigationListener();
        this.runInitializers();
    }

    /**
     * Runs all initializers that have been registered.
     * @private
     */
    runInitializers() {
        this.initializers.forEach(initializer => {
            initializer.initialize(this);
        });
    }

    installBrowserNavigationListener() {
        if (typeof window === 'undefined' || typeof window.addEventListener !== 'function') {
            return;
        }
        window.addEventListener('pagehide', () => this.prepareForBrowserNavigation());
        window.addEventListener('beforeunload', () => this.prepareForBrowserNavigation());
    }

    prepareForBrowserNavigation() {
        this.browserNavigationInProgress = true;
        if (this.eventConnector && typeof this.eventConnector.closeForBrowserNavigation === 'function') {
            this.eventConnector.closeForBrowserNavigation();
        }
    }

    isBrowserNavigationInProgress() {
        return this.browserNavigationInProgress;
    }


    start() {
        this.eventPublisher.publish(EventType.APP_INSTANCE_CREATED, this);
        this.initializing = true;
        this.connectEventSources(null);
        this.httpClient.loadConfig()
            .then(config => this.connectEventSources(config))
            .then(config => this.pageController.setConfig(config))
            .then(config => this.httpClient.loadMessages().then(() => config))
            .then(config => {
                if (this.eventConnector && typeof this.eventConnector.setPendingEventTtlMs === 'function') {
                    this.eventConnector.setPendingEventTtlMs(config.pendingEventTtlSeconds * 1000);
                }
                return config;
            })
            .then(config => this.frontletContainers.setConfig(config))
            .then(config => this.includes.loadIncludes(config))
            .then(config => this.frontlets.loadFrontlets(config))
            .then(config => this.pages.loadPages(config))
            .then(() => this.pageController.displayPageForUrl(document.location.pathname + document.location.search))
            .then(() => this.setupLinkInterceptor())
            .then(() => {
                this.initializing = false;
                this.eventPublisher.publish(EventType.APP_INITIALIZED, this);
            })
            .catch(e => {
                this.initializing = false;
                handleError(e);
            });
    }

    checkAuthenticationAfterSseError(endpointUrl, recovered = false) {
        const now = Date.now();
        const retry = recovered && this.authenticationCheckFailed;
        if (this.authenticationCheckRunning) {
            if (recovered) this.recoveredDuringAuthenticationCheck = true;
            return;
        }
        if (!retry && now - this.lastAuthenticationCheckAt < this.authenticationCheckIntervalMs) {
            return;
        }
        if (!this.pageController || !this.pageController.resolvedURL) {
            return;
        }
        this.authenticationCheckRunning = true;
        this.recoveredDuringAuthenticationCheck = false;
        this.authenticationCheckFailed = false;
        this.lastAuthenticationCheckAt = now;
        return this.pageController.refreshCurrentPage()
            .catch(() => {
                // PageController has already reported the error. Retry when the stream recovers.
                this.authenticationCheckFailed = true;
            })
            .finally(() => {
                this.authenticationCheckRunning = false;
                // The stream can reopen before the failed HTTP check settles. Coalesce
                // recoveries and bound the immediate retry even if it also fails.
                if (!retry && this.authenticationCheckFailed && this.recoveredDuringAuthenticationCheck
                        && !this.isBrowserNavigationInProgress()) {
                    return this.checkAuthenticationAfterSseError(endpointUrl, true);
                }
            });
    }

    /**
     * Sets up global link interceptor to prevent full page reloads for internal links.
     * Intercepts all <a href> clicks and routes internal links through the PageController.
     * @private
     */
    setupLinkInterceptor() {
        document.addEventListener('click', (event) => {
            // Find the closest anchor element
            const link = event.target.closest('a[href]');
            if (!link) return;

            // Skip if link already has MEAK handler (m:page, m:frontlet, m:action)
            if (link.hasAttribute('m:page') ||
                link.hasAttribute('m:frontlet') ||
                link.hasAttribute('m:action') ||
                link.hasAttribute('m:modal')) {
                return;
            }

            const href = link.getAttribute('href');

            // Only intercept internal links
            if (this.isInternalLink(href)) {
                event.preventDefault();
                this.pageController.displayPageForUrl(href);
            }
        });
    }

    /**
     * Checks if a link is internal (same-origin, not external protocol).
     * @private
     * @param {string} href - The href attribute value
     * @returns {boolean} True if the link is internal
     */
    isInternalLink(href) {
        if (!href) return false;

        // External protocols
        if (href.startsWith('http://') ||
            href.startsWith('https://') ||
            href.startsWith('//') ||
            href.startsWith('mailto:') ||
            href.startsWith('tel:') ||
            href.startsWith('javascript:')) {
            return false;
        }

        // Hash-only links (same page anchor)
        if (href.startsWith('#')) {
            return false;
        }

        // Download links
        if (href.startsWith('data:') || href.startsWith('blob:')) {
            return false;
        }

        return true;
    }

    createEventConnectorIfSupported(clientId) {
        if (typeof EventSource !== 'undefined') {
            return new SseConnector(clientId);
        }
        return null;
    }

    connectEventSources(config) {
        if (this.eventConnector && typeof this.eventConnector.connectAll === 'function') {
            this.eventConnector.connectAll(this.sseEndpointUrls(config))
                .catch(e => reportError('[SSE] error connecting event source', e));
        }
        return config;
    }

    sseEndpointUrls(config) {
        const endpoints = [this.sseEndpointUrl()];
        if (config) {
            this.addSseEndpointUrls(endpoints, config.pageAttributes);
            this.addSseEndpointUrls(endpoints, config.frontletAttributes);
        }
        return [...new Set(endpoints)];
    }

    addSseEndpointUrls(endpoints, attributesById) {
        if (!attributesById) {
            return;
        }
        for (const attributes of Object.values(attributesById)) {
            if (attributes && attributes.host) {
                endpoints.push(this.sseEndpointUrlForHost(attributes.host));
            }
        }
    }

    sseEndpointUrlForHost(host) {
        if (host.endsWith('/')) {
            return host.substring(0, host.length - 1) + "/meak/events";
        }
        return host + "/meak/events";
    }

    sseEndpointUrl() {
        if (window.location && window.location.origin) {
            return window.location.origin + "/meak/events";
        }
        const protocol = window.location.protocol === 'https:' ? 'https://' : 'http://';
        return protocol + window.location.host + "/meak/events";
    }

    clientId() {
        var clientId = localStorage.getItem('meak.clientId');
        if (!clientId) {
            clientId = randomString();
            localStorage.setItem('meak.clientId', clientId);
        }
        return clientId;
    }

    submitForm(id, action) {
        const form = document.getElementById(id);
        if (form) {
            const formHandler = this.tagHandlers.getHandler(form);
            if (formHandler && formHandler.type === 'form-handler') {
                formHandler.submit(action);
            } else {
                console.error('No form handler found for form with id: ' + id);
            }
        } else {
            console.error('No form found with id: ' + id);
        }
    }

}
