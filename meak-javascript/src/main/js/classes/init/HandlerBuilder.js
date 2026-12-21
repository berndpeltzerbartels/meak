/**
 * Factory for creating TagHandlers for DOM tags.
 * (Formerly: Decorator, now Factory pattern)
 */
class HandlerBuilder {

    /**
     * @param {DomAccessor} domAccessor
     * @param {Client} client for actions and model
     * @param {Frontlets} frontlets
     * @param {Includes} includes
     * @param {FrontletContainers} frontletContainers
     * @param {TagHandlers} tagHandlers
     * @param {Initializer} initializer
     */
    constructor(domAccessor, client, frontlets, includes, frontletContainers, tagHandlers, initializer) {
        this.domAccessor = domAccessor;
        this.client = client;
        this.frontlets = frontlets;
        this.includes = includes;
        this.frontletContainers = frontletContainers;
        this.tagHandlers = tagHandlers;
        this.initializer = initializer;
    }

    /**
     * Creates handlers for a node (recursively for child nodes).
     * @param {Node} node 
     * @param {TagHandler} parentHandler 
     */
    create(node, parentHandler) {
        if (!parentHandler) {
            parentHandler = new RootTagHandler(node);
            this.tagHandlers.mapRootHandler(node, parentHandler);
        }
        if ((isElement(node) && !node.getAttribute('ignore')) || isDocumentFragment(node)) {
            this.createElementHandler(node, parentHandler);
        } else {
            this.createTextNodeHandler(node, parentHandler);
        }
        return parentHandler;
    }

    /**
    * Creates a handler for an element and its attributes/children.
    * @private
    * @param {Element} element
    * @param {TagHandler} parentHandler
    */
    createElementHandler(element, parentHandler) {
        let handler;
        if (element.getAttribute
            && (element.getAttribute('m:binding') || element.getAttribute('m:error-binding'))
            && (element.getAttribute('m:error-class') || element.getAttribute('m:error-style'))) {
            parentHandler.addDescendantHandler(new ErrorStyleHandler(element));
        }
        switch (element.localName) {
            case 'm:raw': {
                // Insert content as HTML (default) or as text if text="true"
                const isText = element.getAttribute('text') === 'true';
                const rawContent = nodeListToArray(element.childNodes).map(n => {
                    if (n.nodeType === 3) {
                        return n.nodeValue;
                    }
                    if (n.outerHTML !== undefined) {
                        return n.outerHTML;
                    }
                    if (typeof n.asString === 'function') {
                        return n.asString();
                    }
                    return '';
                }).join('');
                if (isText) {
                    // Insert as plain text node
                    const textNode = document.createTextNode(rawContent);
                    const parent = element.parentNode;
                    parent.insertBefore(textNode, element);
                    parent.removeChild(element);
                } else {
                    // Insert as HTML, but keep DOM structure and listeners
                    const parent = element.parentNode;
                    while (element.firstChild) {
                        parent.insertBefore(element.firstChild, element);
                    }
                    parent.removeChild(element);
                }
                return;
            }
            case 'm:include':
                handler = this.createIncludeHandler(element);
                this.tagHandlers.mapHandler(element, handler);
                parentHandler.addDescendantHandler(handler);
                return; // Include has no child handlers - content gets replaced
            case 'm:foreach':
                handler = parentHandler.addDescendantHandler(this.createForeachHandler(element));
                this.tagHandlers.mapHandler(element, handler);
                return; // Do not evaluate child nodes here!
            case 'm:frontlet-container':
            case 'm:frontlet-container':
                handler = this.createFrontletContainerHandler(element);
                this.tagHandlers.mapHandler(element, handler);
                parentHandler.addDescendantHandler(handler);
                this.validateNoParentStorageBinding(handler);
                this.createChildNodeHandlers(element, handler);
                return;
            case 'm:parameter':
                handler = new ParameterTagHandler(element, parentHandler);
                parentHandler.addDescendantHandler(handler);
                break;
            case 'm:global-messages':
                handler = new GlobalMessageTagHandler(element);
                break;
            case 'input':
                if (element.getAttribute('m:binding')) {
                    handler = this.createInputHandler(element);
                }
                break;
            case 'textarea':
                if (element.getAttribute('m:binding')) {
                    handler = new InputTagHandler(element);
                }
                break;
            case 'select':
                if (element.getAttribute('m:binding')) {
                    handler = this.createSelectHandler(element);
                }
                break;
            case 'form':
                if (element.getAttribute('m:binding')) {
                    handler = this.createFormHandler(element);
                }
                break;
            case 'submit':
                if (element.getAttribute('m:action')) {
                    handler = this.createSubmitHandler(element);
                }
                break;
            case 'button':
                if (element.hasAttribute('m:logout')) {
                    handler = new LogoutButtonHandler(element);
                } else if (element.getAttribute('m:page') || element.getAttribute('m:frontlet') || element.getAttribute('m:action') || element.getAttribute('m:modal')) {
                    handler = this.createButtonHandler(element);
                }
                break;
            case 'a':
                if (element.getAttribute('m:page') || element.getAttribute('m:frontlet') || element.getAttribute('m:action') || element.getAttribute('m:modal')) {
                    handler = this.createLinkHandler(element);
                }
                break;
            case 'm:message':
                handler = new MessageTagHandler(element);
                break;
            case 'm:if':
                handler = new IfTagHandler(element);
                break;
            case 'm:storage-binding':
                handler = new StorageBindingHandler(element);
                break;
        }
        
        if (!handler && isElement(element) && element.getAttribute('m:selection-group')) {
            handler = new SelectionGroupHandler(element);
        }
        if (isElement(element)) { 
            this.initializeAttributes(element, handler ? handler : parentHandler); 
        }
        if (isElement(element) && element.getAttribute('m:drag')) {
            (handler ? handler : parentHandler).addDescendantHandler(new DragHandler(element));
        }
        if (isElement(element) && element.getAttribute('m:drop')) {
            (handler ? handler : parentHandler).addDescendantHandler(new DropActionHandler(element, this.client, this.frontletContainers));
        }
        if (handler) {
            parentHandler.addDescendantHandler(handler);
            this.tagHandlers.mapHandler(element, handler);
            this.createChildNodeHandlers(element, handler);
        } else {
            this.createChildNodeHandlers(element, parentHandler);
        }
        return handler;
    }

    /**
     * Creates an InputTagHandler.
     * @private
     * @param {Element} element
     */
    createInputHandler(element) {
        switch (element.getAttribute('type')) {
            case 'checkbox':
                return new CheckboxTagHandler(element);
            case 'radio':
                return new RadioTagHandler(element);
            case 'file':
                return new FileInputHandler(element);
            default:
                return new InputTagHandler(element);
        }
    }

    /**
     * Creates a SelectTagHandler.
     * @private
     * @param {Element} element
     */
    createSelectHandler(element) {
        return new SelectTagHandler(element, this.tagHandlers);
    }

    /**
     * Initializes attribute handlers for dynamic attributes.
     * @private
     * @param {Element} element 
     * @param {TagHandler} parentHandler
     */
    initializeAttributes(element, parentHandler) {
        for (let attrName of element.getAttributeNames()) {
            let attrValue = element.getAttribute(attrName);
            if (attrName === 'm:selection-group') {
                if (parentHandler.type !== 'selection-group-handler' || parentHandler.tag !== element) {
                    parentHandler.addDescendantHandler(new SelectionGroupHandler(element, attrName));
                }
            }
            else if (attrName === 'm:selection-class') {
                parentHandler.addDescendantHandler(new SelectionClassHandler(element, attrName));
            }
            else if (attrName === 'm:src' && attrValue.indexOf('${') !== -1) {
                parentHandler.addDescendantHandler(new AttributeHandler(element, attrName, null, 'src'));
            }
            else if (attrValue.indexOf('${') !== -1) {
                parentHandler.addDescendantHandler(new AttributeHandler(element, attrName));
            }
        }
    }

    /**
    * Creates a FormHandler.
    * @private
    * @param {Element} formElement 
    */
    createFormHandler(formElement) {
        return new FormHandler(formElement, this.client);
    }

    /**
     * Creates a TextNodeHandler for dynamic text nodes.
     * @private
     * @param {Element} node
     * @param {TagHandler} parentHandler
     */
    createTextNodeHandler(node, parentHandler) {
        if (node.nodeValue && node.nodeValue.indexOf('${') !== -1) {
            let handler = new TextNodeHandler(node);
            parentHandler.addDescendantHandler(handler);
            return handler;
        }
    }

    /**
    * Creates handlers for all child nodes.
    * @private
    * @param {Element} element
    * @param {TagHandler} parentHandler 
    */
    createChildNodeHandlers(element, parentHandler) {
        for (const child of nodeListToArray(element.childNodes)) {
            this.create(child, parentHandler);
        }
    }

    /**
     * Creates a link handler depending on the attribute.
     * <a m:page..> or <a m:frontlet..> or <a m:action..> or <a m:modal..>
     * @private
     * @param {Element} element
     * @returns {TagHandler}
     */
    createLinkHandler(element) {
        let handler;
        if (element.getAttribute('m:page')) {
            handler = new PageLinkHandler(element);
        }
        if (element.getAttribute('m:modal')) {
            handler = new ModalLinkHandler(element);
        } else if (element.getAttribute('m:frontlet')) {
            handler = new FrontletLinkHandler(element, this.frontletContainers);
        } else if (element.getAttribute('m:action')) {
            handler = new ActionLinkHandler(element, this.client, this.frontletContainers);
        }
        return handler;
    }

    /**
     * Creates a ForeachHandler.
     * @private
     * @param {Element} foreach 
     * @returns {TagHandler}
     */
    createForeachHandler(foreach) {
        return new ForeachHandler(foreach, this.tagHandlers);
    }

    /**
     * Creates a FormSubmitterHandler.
     * @private
     * @param {Element} element
     */
    createSubmitHandler(element) {
        return new FormSubmitterHandler(element);
    }

    /**
     * Creates an ActionButtonHandler.
     * @private
     * @param {Element} element
     */
    createButtonHandler(element) {
        if (element.getAttribute('m:modal')) {
            return new ModalButtonHandler(element);
        }
        if (element.getAttribute('m:action')) {
            return new ActionButtonHandler(element, this.client, this.frontletContainers);
        }
        if (element.getAttribute('m:page')) {
            return new PageButtonHandler(element);
        }
        if (element.getAttribute('m:frontlet')) {
            return new FrontletButtonHandler(element, this.frontletContainers);
        }
    }

    /**
     * Creates an IncludeHandler.
     * @private
     * @param {Element} element
     * @returns {IncludeHandler}
     */
    createIncludeHandler(element) {
        return new IncludeHandler(element, this.includes, this.initializer);
    }

    /**
     * Creates a FrontletContainerHandler.
     * @private
     * @param {Element} container 
     * @returns {TagHandler}
     */
    createFrontletContainerHandler(container) {
        return new FrontletContainerHandler(
            container,
            this.frontlets,
            this.frontletContainers,
            this.tagHandlers
        );
    }

    validateNoParentStorageBinding(handler) {
        let parent = handler.parentHandler;
        while (parent) {
            if (parent instanceof StorageBindingHandler) {
                console.error('Storage binding on parent element is not allowed for frontlet containers.', handler.tag, parent.tag);
                throw new Error('Storage binding on parent element is not allowed for frontlet containers.');
            }
            parent = parent.parentHandler;
        }
    }
}
