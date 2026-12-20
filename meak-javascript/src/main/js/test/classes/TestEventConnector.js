
class TestEventConnector {

    constructor(clientId) {
        this.clientId = clientId;
    }

    setPendingEventTtlMs(_) {
    }

    ensureConnected() {
        return Promise.resolve();
    }

    simulatePushEvent(updateEventKey) {
        // The primary test client exists before it has a page or any frontlets.
        if (!app.pageController.resolvedURL) return Promise.resolve(false);
        return app.pageController.handleUpdateEvents([updateEventKey])
            .then(pageUpdated => {
                if (!pageUpdated) {
                    return app.frontletContainers.handleUpdateEvents([updateEventKey]);
                }
                return pageUpdated;
            })
            .catch(e => reportError('TestEventConnector failed for update-event key=' + updateEventKey, e));
    }
}
