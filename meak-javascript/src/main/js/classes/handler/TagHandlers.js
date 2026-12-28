class TagHandlers {

    constructor() {
        this.rootHandlers = new Map();
        this.handlers = new Map();
    }

    unmapTree(node) {
        this.rootHandlers.delete(node);
        this.handlers.delete(node);
        for (const child of nodeListToArray(node.childNodes)) this.unmapTree(child);
    }

    mapHandler(element, handler) {
        this.handlers.set(element, handler);
    }
    getHandler(element) {
        return this.handlers.get(element);
    }

    mapRootHandler(element, handler) {
        this.rootHandlers.set(element, handler);
    }

    getRootHandler(element) {
        return this.rootHandlers.get(element);
    }

}