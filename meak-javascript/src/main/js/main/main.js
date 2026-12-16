 var app;

/** @noinline */
function main() {
    app = new Application();
    app.eventPublisher.listeners = eventListenerRegistry.listeners;
    installPublicApi();
    app.start();

    // backward-button
    window.addEventListener('popstate', event => app.history.onPopState(event));

}

function installPublicApi() {
    installMeakPublicApi({
        submitForm(formId, action) {
            return app.submitForm(formId, action);
        },

        openPage(url) {
            return app.pageController.displayPageForUrl(url);
        },

        isEventStreamConnected() {
            return !!(app.eventConnector && app.eventConnector.isConnected());
        },

        closeEventStreams() {
            if (app.eventConnector) {
                app.eventConnector.close();
            }
        }
    });
}

function installMeakPublicApi(methods) {
    const currentApi = window['MEAK'] || {};
    const api = {};
    for (const key in currentApi) {
        api[key] = currentApi[key];
    }
    for (const key in methods) {
        api[key] = methods[key];
    }
    if (typeof MEAK !== 'undefined') {
        MEAK = api;
    }
    window['MEAK'] = Object.freeze ? Object.freeze(api) : api;
}


window['main'] = main;
