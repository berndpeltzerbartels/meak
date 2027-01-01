class FrontletContainers {


    constructor() {
        this.containers = new Map();
        this.anonymousContainers = new Set();
    }

    /**
     * 
     * @param {String} id
     * @returns {Element} 
     */
    findContainer(id) {
        return this.containers.get(id);
    }

    /**
     * Get the handler for a frontlet container by its ID
     * @param {String} id
     * @returns {FrontletContainerHandler}
     */
    get(id) {
        var element = this.findContainer(id);
        if (!element) {
            return undefined;
        }
        return app.tagHandlers.getHandler(element);
    }

    /**
     * 
     * @param {ClientConfig} config 
     * @returns 
     */
    setConfig(config) {
        this.config = config;
        return Promise.resolve(config);
    }

    handleUpdateEventsNow(eventIds, skipGeneration) {
        const promises = [];
        eventIds.forEach(eventId => {
            const frontletIds = this.frontletIdForUpdateEvent(eventId);
            frontletIds.forEach(frontletId => {
                const handlers = this.findActiveContainerHandlersByFrontletId(frontletId);
                handlers
                    .filter(handler => skipGeneration === undefined || handler.lastModelLoadGeneration !== skipGeneration)
                    .forEach(handler => promises.push(handler.refreshForUpdateEvent()));
            });
        });
        return Promise.all(promises);
    }

    frontletIdForUpdateEvent(eventId) {
        var frontletIds = [];
        for (var frontletId of Object.keys(this.config.frontletAttributes)) {
            var frontletAttributes = this.config.frontletAttributes[frontletId];
            if (frontletAttributes.updateEventKeys.includes(eventId)) {
                frontletIds.push(frontletId);
            }
        }
        return frontletIds;
    }


    /**
     * 
     * @param {string} frontletId
     * @returns {FrontletContainerHandler}
     */
    findActiveContainerHandlersByFrontletId(frontletId) {
        const handlers = [];
        const collect = element => this.addHandlerIfMatching(handlers, element, frontletId);
        this.containers.forEach(collect);
        this.anonymousContainers.forEach(collect);
        return handlers;
    }

    addHandlerIfMatching(handlers, element, frontletId) {
        if (!element.parentNode) {
            return;
        }
        var handler = app.tagHandlers.getHandler(element);
        if (handler && handler.frontletInstance && handler.frontletInstance.frontlet.id === frontletId) {
            if (handlers.indexOf(handler) < 0) {
                handlers.push(handler);
            }
        }
    }

    /**
     * @param {Element} element 
     * @param {String} id
     */
    addContainer(element, id) {
        if (id) {
            this.containers.set(id, element);
        } else {
            this.anonymousContainers.add(element);
        }
    }

    removeContainer(element, id) {
        if (!id) {
            this.anonymousContainers.delete(element);
        } else if (this.containers.get(id) === element) {
            this.containers.delete(id);
        }
    }

    deactivateAll() {
        this.containers.clear();
        this.anonymousContainers.clear();
    }

    reset() {
        this.deactivateAll();
    }
}
