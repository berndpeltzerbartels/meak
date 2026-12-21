class BodyTagHandler extends TagHandler {


    /**
     * @param {TagHandlers} tagHandlers
     */
    constructor(tagHandlers) {
        super(getElementByTagName('body'));
        this.tagHandlers = tagHandlers;
        this.type = 'body-handler';
        this.attributeHandlers = [];
        this.persistentNodes = { start: [], end: [] };
        this.data = undefined;
        this.buffer = undefined;
        this.releasedBodyTemplate = undefined;

        // Keep persistent nodes visible even if the first page request fails.
        const nodesToScan = this.nodeListToArray(this.tag.childNodes);
        for (const node of nodesToScan) {
            if (node.nodeType === Node.ELEMENT_NODE && node.getAttribute('ignore') === 'true') {
                if (node.getAttribute('ignore-position') === 'start') {
                    this.persistentNodes.start.push(node);
                } else { // Default or ignore-position="end"
                    this.persistentNodes.end.push(node);
                }
            }
        }
    }
    /**
     * Commits the buffer to the real body element.
     * Removes all non-persistent children and inserts the buffer between persistent start and end nodes.
     * @public
     * @returns {Promise<void>} 
    */
    commitBuffer() {
        return new Promise((resolve, _) => {
            if (this.releasedBodyTemplate) {
                for (var node of this.nodeListToArray(this.tag.childNodes)) {
                    if (this.isPersistentNode(node)) {
                        continue;
                    }
                    this.tag.removeChild(node);
                    this.releasedBodyTemplate.appendChild(node);
                }
                this.releasedBodyTemplate = undefined;
            }
            var marker = this.firstVisiblePersistentEndNode();
            while (this.buffer.firstChild) {
                this.tag.insertBefore(this.buffer.firstChild, marker);
            }
            this.buffer = undefined;
            resolve();
        });
    }


    /**
     * @returns {Promise<void>}
     */
     // TODO : Is this used anywhere?
    initBuffer() {
        return new Promise((resolve, _) => {
            // Build the next page body off-DOM. The current body stays visible until commitBuffer().
            this.buffer = document.createDocumentFragment();
            resolve();
        });
    }



    /**
     * @public
     * @param {Data} data
     * @returns {Promise}
     */
    refresh(data) {
        this.data = data;
        return this.refreshAttributes(this.data)
            .then(() => this.refreshDescendantHandlers(data));
    }

    /**
     * @private
     * @param {Data} data
     * @returns {Promise}
     */
    refreshAttributes(data) {
        const attributePromises = this.attributeHandlers.map(h => h.refresh(data));
        return Promise.all(attributePromises);
    }

    /**
    * Rebuilds the body with persistent nodes and new content from the template.
    * @public
    * @param {DocumentFragment} bodyTemplate Contains the new content.
    */
    bind(bodyTemplate) {
        this.bodyTemplate = bodyTemplate;
        var target = this.buffer || this.tag;
        const marker = this.buffer ? null : this.firstVisiblePersistentEndNode();
        while (bodyTemplate.firstChild) {
            target.insertBefore(bodyTemplate.firstChild, marker);
        }
        var bodyTemplateHandler = this.tagHandlers.getRootHandler(bodyTemplate);
        this.addDescendantHandler(bodyTemplateHandler);
    }

    /**
    * Moves all dynamic children from the body-tag back to the bodyTemplate.
    * Persistent nodes stay attached.
    * @public
    * @param {Element} bodyTemplate
    */
    release(bodyTemplate) {
        if (this.buffer) {
            this.releasedBodyTemplate = bodyTemplate;
            this.descendantHandlers = [];
            return;
        }
        for (var node of this.nodeListToArray(this.tag.childNodes)) {
            if (this.isPersistentNode(node)) continue;
            this.tag.removeChild(node);
            bodyTemplate.appendChild(node);
        }
        this.descendantHandlers = [];
    }

    /**
    * @public
    * @param {any} attributes
    */
    bindAttributes(attributes) {
        // Bind attributes to the body tag, creating AttributeHandlers for dynamic values
        for (var name of Object.keys(attributes)) {
            let attribute = attributes[name];
            // Body attributes arrive as template source over JSON. Unlike innerHTML,
            // setAttribute does not decode character references. Parse in attribute
            // context so quoted text stays data and is decoded exactly once.
            if (attribute.includes('&') && typeof DOMParser !== 'undefined') {
                const quoted = attribute.replace(/"/g, '&quot;').replace(/</g, '&lt;');
                const doc = new DOMParser().parseFromString('<body data-value="' + quoted + '">', 'text/html');
                attribute = doc.body.getAttribute('data-value');
            }
            this.tag.setAttribute(name, attribute);
            if (attribute.indexOf('${') != -1) {
                this.attributeHandlers.push(new AttributeHandler(this.tag, name));
            }
        }
    }

    /**
    * Removes all attributes from body-tag, except onload.
    * @public
    */
    clearAttributes() {
        // Removes all attributes from the body tag, except 'onload'.
        for (var name of this.tag.getAttributeNames()) {
            if (name == 'onload') {
                continue;
            }
            this.tag.removeAttribute(name);
        }
        this.attributeHandlers = [];
    }

    firstVisiblePersistentEndNode() {
        for (const node of this.persistentNodes.end) {
            if (node.parentNode === this.tag) {
                return node;
            }
        }
        return null;
    }

    isPersistentNode(node) {
        return this.persistentNodes.start.includes(node) || this.persistentNodes.end.includes(node);
    }
}
