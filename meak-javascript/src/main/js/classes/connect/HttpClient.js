/**
 * @typedef HttpClient
 * @property {HttpConnector} httpConnector
 * @property {ClientConfig} config
 * @property {string} clientId
 * @property {zoneId}
 * @property {Config} config
 */
class HttpClient extends Client {

    /**
     * @param {HttpConnector} httpConnector
     * @param {string} clientId
     */
    constructor(httpConnector, clientId) {
        super(clientId);
        this.httpConnector = httpConnector;
        this.clientId = clientId;
        this.resolvedURL = undefined;
    }

    async loadConfig() {
        const response = await this.httpConnector.get('/meak/config', {});
        const config = this.deserializeConfig(response.responseText);
        if (config.distributedHostsEnabled) await this.loadDistributedConfigs(config);
        this.config = config;
        return config;
    }

    async loadDistributedConfigs(config) {
        const hosts = await this.loadDistributedHosts();
        if (!hosts || hosts.length === 0) {
            return config;
        }
        for (const host of hosts) {
            const response = await this.httpConnector.get(this.resolveUri(host, '/meak/config'), {});
            const remoteConfig = this.deserializeConfig(response.responseText);
            this.mergeRemoteConfig(config, remoteConfig, host);
        }
        return config;
    }

    async loadDistributedHosts() {
        const response = await this.httpConnector.get('/meak/distributed/hosts', {});
        return JSON.parse(response.responseText);
    }

    mergeRemoteConfig(config, remoteConfig, host) {
        // A shared module (e.g. authentication) may register the same page in
        // every runtime. Discovery must never move a local login to another host.
        for (const pageId of remoteConfig.pageIds || []) {
            if (!config.pageIds.includes(pageId)) config.pageIds.push(pageId);
        }
        for (const frontletId of remoteConfig.frontletIds || []) {
            if (!config.frontletIds.includes(frontletId)) config.frontletIds.push(frontletId);
        }
        for (const includeId of remoteConfig.includeIds || []) {
            if (!config.includeIds.includes(includeId)) config.includeIds.push(includeId);
        }
        for (const pageId of Object.keys(remoteConfig.pageAttributes || {})) {
            if (Object.prototype.hasOwnProperty.call(config.pageAttributes, pageId)) continue;
            remoteConfig.pageAttributes[pageId].host = host;
            config.pageAttributes[pageId] = remoteConfig.pageAttributes[pageId];
        }
        for (const frontletId of Object.keys(remoteConfig.frontletAttributes || {})) {
            if (Object.prototype.hasOwnProperty.call(config.frontletAttributes, frontletId)) continue;
            remoteConfig.frontletAttributes[frontletId].host = host;
            config.frontletAttributes[frontletId] = remoteConfig.frontletAttributes[frontletId];
        }
    }

    async loadMessages(locale) {
        const uri = locale ? '/meak/messages?locale=' + encodeURIComponent(locale) : '/meak/messages';
        const response = await this.httpConnector.get(uri, {});
        app.messages = response.responseText ? JSON.parse(response.responseText) : {};
        return app.messages;
    }

    async loadPageHead(pageId) {
        // pageId kann Umlaute, Leerzeichen, Sonderzeichen enthalten
        // encodeURIComponent ist robust für alle Fälle
        const response = await this.httpConnector.get(this.resolvePageUri('/meak/page/head?pageId='+encodeURIComponent(pageId), pageId), {});
        return response.responseText;
    }

    async loadPageBody(pageId) {
        const response = await this.httpConnector.get(this.resolvePageUri('/meak/page/body?pageId='+encodeURIComponent(pageId), pageId), {});
        return response.responseText;
    }

    async loadPageBodyAttributes(pageId) {
        const response = await this.httpConnector.get(this.resolvePageUri('/meak/page/body-attributes?pageId='+encodeURIComponent(pageId), pageId), {});
        try {
            return JSON.parse(response.responseText);
        } catch (error) {
            throw new Error('Invalid JSON for <body> attributes of page ' + pageId + ' (HTTP ' + response.status + '): ' + error.message);
        }
    }

    async loadFrontlet(frontletId) {
        // frontletId kann ebenfalls Sonderzeichen enthalten
        const response = await this.httpConnector.get(this.resolveFrontletUri('/meak/frontlet/html?frontletId='+encodeURIComponent(frontletId), frontletId), {});
        return response.responseText;
    }

    async loadInclude(key) {
        const response = await this.httpConnector.get('/meak/include/html?key='+encodeURIComponent(key), {});
        return response.responseText;
    }


    async loadPageData(resolvedURL, { refresh = false } = {}) {
        if (!refresh) app.messageHandler.clearMessages();
        this.resolvedURL = resolvedURL;
        const request = this.createPageRequest(resolvedURL, null, null);
        try {
            const response = await this.httpConnector.post(this.resolvePageUri('/meak/page/model', resolvedURL.normalizedPath), request, {});
            return this.handleResponse(response);
        } catch (error) {
            return this.handleRequestError('Error during HTTP request to /meak/page/model', error);
        }
    }

    /**
     * @param {FrontletInstance} frontletInstance
     * @param {FrontletState} frontletState
     * @returns {Promise<ServerResponse>}
     */
    async loadFrontletData(frontletInstance, frontletState) {
        // Refreshing one component must not dismiss a toast from another response.
        const request = this.createFrontletRequest(frontletInstance, frontletState, null, null, null);
        try {
            const response = await this.httpConnector.post(this.resolveFrontletUri('/meak/frontlet/model', frontletInstance.frontlet.id), request, {});
            return this.handleResponse(response);
        } catch (error) {
            return this.handleRequestError('Error during HTTP request to /meak/frontlet/model', error);
        }
    }

    async loadFormData(resolvedURL, frontletId, formBindingKey, frontletParameters, modalParameters, load) {
        const request = this.createFormRequest(resolvedURL, frontletId, {}, null, formBindingKey, frontletParameters, modalParameters, load);
        try {
            const response = await this.httpConnector.post(this.resolveFormUri('/meak/form/model', resolvedURL, frontletId), request, {});
            return this.handleResponse(response);
        } catch (error) {
            return this.handleRequestError('Error during HTTP request to /meak/form/model', error);
        }
        return this.handleResponse(response);
    }

    async frontletLinkAction(frontletInstance, frontletState, action, actionParameters, actionArguments) {
        const sourceURL = app.pageController.resolvedURL;
        const sourceFrontletActive = PageController.actionSource(frontletInstance.containerHandler);
        app.messageHandler.clearMessages();
        const request = this.createFrontletRequest(frontletInstance, frontletState, action, {}, actionParameters, actionArguments);
        try {
            const response = await this.httpConnector.post(this.resolveFrontletUri('/meak/frontlet/action', frontletInstance.frontlet.id), request, {});
            const result = await this.handleResponse(response);
            result.sourceURL = sourceURL;
            result.sourceFrontletActive = sourceFrontletActive;
            return result;
        } catch (error) {
            return this.handleRequestError('Error during HTTP request to /meak/frontlet/action', error);
        }
    }

    async pageLinkAction(resolvedURL, action, actionParameters, actionArguments) {
        const sourceURL = app.pageController.resolvedURL;
        app.messageHandler.clearMessages();
        const request = this.createPageRequest(resolvedURL, {}, action, actionParameters, actionArguments);
        try {
            const response = await this.httpConnector.post(this.resolvePageUri('/meak/page/action', resolvedURL.normalizedPath), request, {});
            const result = await this.handleResponse(response);
            result.sourceURL = sourceURL;
            return result;
        } catch (error) {
            return this.handleRequestError('Error during HTTP request to /meak/page/action', error);
        }

    }

    async formAction(resolvedURL, frontletId, formData, action, formBindingKey, frontletParameters, modalParameters, actionParameters, uploads) {
        const sourceURL = app.pageController.resolvedURL;
        app.messageHandler.clearMessages();
        const request = this.createFormRequest(resolvedURL, frontletId, formData, action, formBindingKey, frontletParameters, modalParameters, undefined, actionParameters);
        try {
            const response = await this.httpConnector.post(this.resolveFormUri('/meak/form/action', resolvedURL, frontletId), request, {}, uploads);
            const result = await this.handleResponse(response, { formSubmission: true });
            result.sourceURL = sourceURL;
            return result;
        } catch (error) {
            return this.handleRequestError('Error during HTTP request to /meak/form/action', error);
        }
    }


    async sendRenewTokenRequest(renewToken) {
        try {
            const response = await this.httpConnector.post('/meak/token/renew', { Authorization: 'Bearer ' + renewToken, renewToken: renewToken }, {});
            return this.deserializeResponse(response);
        } catch (error) {
            return this.handleRequestError('Error during HTTP request to /meak/token/renew', error);
        }
    }

    handleRequestError(message, error) {
        if (error && error.type === 'redirect') {
            return Promise.reject(error);
        }
        reportError(message, error);
        return Promise.reject(error);
    }

    forwardToLoginPage(response) {
        var redirectUri = response.getResponseHeader('Location');
        this.forward(redirectUri);
    }

    forward(redirectUri) {
        if (typeof app !== 'undefined' && app.isTestApplication === true && typeof app.forward === 'function') {
            return app.forward(redirectUri);
        }
        if (typeof app !== 'undefined' && typeof app.prepareForBrowserNavigation === 'function') {
            app.prepareForBrowserNavigation();
        }
        window.location.href = redirectUri;
    }

    authorizationRequired(response) {
        return response.status === 401;
    }

    serverError(response) {
        return response.status >= 500 && response.status < 600;
    }

    isAjaxRedirect(response) {
        return response.status == 302 || response.status == 303 || response.status == 307 || response.status == 308;
    }

    doBrowserRedirect(response) {
        var redirectUri = response.getResponseHeader('Location');
        this.forward(redirectUri);
    }

    isBrowserRedirect(response) {
        return !this.isAjaxRedirect(response) && response.getResponseHeader('Location');
    }

    handleServerError(response) {
        console.error('Server error occurred:', response); // do not use reportError(...), here
        return app.messageHandler.reportServerError(this.readServerErrorMessage(response));
    }

    readServerErrorMessage(response) {
        if (!response || !response.responseText) {
            return 'Internal server error';
        }
        try {
            var parsed = JSON.parse(response.responseText);
            return parsed.message || response.responseText;
        } catch (e) {
            return response.responseText;
        }
    }

    resolvePageUri(path, normalizedPath) {
        return this.resolveUri(this.config.getPageHost(normalizedPath), path);
    }

    resolveFrontletUri(path, frontletId) {
        return this.resolveUri(this.config.getFrontletHost(frontletId), path);
    }

    resolveFormUri(path, resolvedURL, frontletId) {
        if (frontletId) {
            return this.resolveFrontletUri(path, frontletId);
        }
        return this.resolvePageUri(path, resolvedURL.normalizedPath);
    }

    resolveUri(host, path) {
        if (!host) {
            return path;
        }
        if (host.endsWith('/') && path.startsWith('/')) {
            return host.substring(0, host.length - 1) + path;
        }
        if (!host.endsWith('/') && !path.startsWith('/')) {
            return host + '/' + path;
        }
        return host + path;
    }
}
