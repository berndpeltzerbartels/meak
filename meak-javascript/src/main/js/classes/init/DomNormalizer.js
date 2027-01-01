/**
 * @class DomNormalizer
 * @package classes/init
 * @access public
 * @description
 * Because some tags can get expressed by attributes and by a special element, 
 * we want to normalize the document. One of the reasons to do so is to avoid 
 * a tag handler has to deal with to types of attributes (with and without meak-namespace).
 * 
 * Addidionally, on some cases, we are looking for parent tags. Normalization helps to
 * avoid double search.
 * 
 * The document tree is updated to fulfill the following rules:
 * <ul>
 *  <li>Framework elements get replaced by valid html elements, if necessary for correct rendering</li>
 *  <li>Loop attributes are getting replaced by use of the framework's foreach-tag.</li>
 *  <li>Handlers demanded by a framework attribute arre replaced by framework's child tag.</li>
 * </ul>
 * 
 * @property {Element} root
 * @property {DomAccessor} domAccessor
 */
class DomNormalizer {

    /**
    * 
    * @param {Element} root
    * @param {DomAccessor} domAccessor
     */
    constructor(root, domAccessor) {
        this.root = root;
        this.domAccessor = domAccessor;
    }

    /**
     * @public
     */
    normalize() {
        return this.doNormalize(this.root);
    }

    /**
     * @private
     * @param {Element} element 
     */
    doNormalize(element) {
        var normalizedElement = element;
        if (this.isFrameworkInclude(element)) {
            // Include tags are not normalized, just processed by IncludeHandler
            normalizedElement = element;
        } else if (this.isFrameworkLink(element) || this.isFrameworkActionLink(element)) {
            normalizedElement = this.replaceFrameworkLinkByHtml(element);
        } else if (this.isFrameworkForm(element)) {
            normalizedElement = this.replaceFrameworkFormTagByHtml(element);
        } else if (this.isFrameworkInput(element)) {
           normalizedElement = this.replaceFrameworkInputByHtml(element);
        } else if (this.isFrameworkTextarea(element)) {
            normalizedElement = this.replaceFrameworkTextareaByHtml(element);
        } else if (this.isFrameworkSubmit(element)) {
            normalizedElement = this.replaceFrameworkSubmitByHtml(element);
        } else if (this.isFrameworkButton(element)) {
            normalizedElement = this.replaceFrameworkButtonByHtml(element);
        } else if (this.isFrameworkSelect(element)) {
            normalizedElement = this.replaceFrameworkSelectByHtml(element);
        } else if (this.isFrameworkCheckbox(element)) {
            normalizedElement = this.replaceFrameworkCheckboxByHtml(element);
        } else if (this.isFrameworkRadio(element)) {
            normalizedElement = this.replaceFrameworkRadioByHtml(element);
        } else if (this.isFrameworkFrontletContainer(element)) {
            normalizedElement = this.replaceFrameworkFrontletContainerByFrontletContainer(element);
        } else if (this.isShortFrontletTag(element)) {
            normalizedElement = this.initializeFrontletContainerByShortFrontletTag(element)
        } else {
            normalizedElement = this.normalizeHtmlElement(element);
        }
        // Normalize selection-class and selection-group attributes (HTML -> m:...)
        if (isElement(element) && element.hasAttribute('selection-class')) {
            element.setAttribute('m:selection-class', element.getAttribute('selection-class'));
            element.removeAttribute('selection-class');
        }
        if (isElement(element) && element.hasAttribute('selection-group')) {
            element.setAttribute('m:selection-group', element.getAttribute('selection-group'));
            element.removeAttribute('selection-group');
        }
        for (var child of nodeListToArray(normalizedElement.childNodes)) {
            if (isElement(child) || isDocumentFragment(child)) {
                this.doNormalize(child);
            }
        }
        return normalizedElement;
    }

    /**
    * Normalizes a html-element, which means
    * this is not a meak-element like e.g. <m:foreach/>
    * @private
    * @param {Element} element
    */
    normalizeHtmlElement(element) {
        if (!element.getAttributeNames) {
            return element; // DocumentFragment
        }
        if (element.getAttribute('m:repeat')) {
            this.surroundWithForeachTag(element);
            element.removeAttribute('m:repeat');
        }
        if (element.getAttribute('m:foreach')) {
            this.embedForeachTag(element);
            element.removeAttribute('m:foreach');
        }
        if (element.getAttribute('m:include')) {
            this.replaceIncludeAttributeByTag(element);
            element.removeAttribute('m:include');
        }
        if (element.getAttribute('m:frontlet-container') || element.getAttribute('m:frontlet-container')) {
            this.initializeFrontletContainerByAttribute(element);
            element.removeAttribute('m:frontlet-container');
            element.removeAttribute('m:frontlet-container');
        }
        if (element.getAttribute('m:message-for')) {
            this.replaceMessageAttributeByChildMessageElement(element);
            element.removeAttribute('m:message-for');
        }
        if (element.getAttribute('m:if')) {
            this.surroundWithIfTag(element);
            element.removeAttribute('m:if');
        }
        if (element.getAttribute('m:storage-binding')) {
            this.surroundWithStorageBindingTag(element);
            element.removeAttribute('m:storage-binding');
        }
        return element;
    }

    /**
   * @private
   * @param {Element} element 
   * @returns {boolean}
   */
    isFrameworkInclude(element) {
        return element.localName == 'm:include';
    }

    /**
   * @private
   * @param {Element} element 
   * @returns {boolean}
   */
    isFrameworkLink(element) {
        return element.localName == 'm:a';
    }

    /**
    * @private
    * @param {Element} element 
    * @returns {boolean}
    */
    isFrameworkActionLink(element) {
        return element.localName == 'm:action';
    }


    /**
   * @private
   * @param {Element} element 
   * @returns {boolean}
   */
    isFrameworkForm(element) {
        return element.localName == 'm:form';
    }

    /**
   * @private
   * @param {Element} element
   * @returns {boolean}
   */
    isFrameworkFrontletContainer(element) {
        return element.localName == 'm:frontlet-container';
    }

    /**
   * @private
   * @param {Element} element
   * @returns {boolean}
   */
    isFrameworkTextarea(element) {
        return element.localName == 'm:textarea';
    }

    /**
     * 
     * @param {Element} element 
     * @returns 
     */
    isFrameworkInput(element) {
        return element.localName == 'm:input';
    }

    /**
     * @private 
     * @param {Element} element
     * @returns {boolean}
     */
    isFrameworkSubmit(element) {
        return element.localName == 'm:submit';
    }

    /**
    * @private 
    * @param {Element} element
    * @returns {boolean}
    */
    isFrameworkButton(element) {
        return element.localName == 'm:button';
    }

    /**
    * @private 
    * @param {Element} element
    * @returns {boolean}
    */
    isFrameworkSelect(element) {
        return element.localName === 'm:select';
    }

    /**
   * @private
   * @param {Element} element
   * @returns {boolean}
   */
    isFrameworkCheckbox(element) {
        return element.localName === 'm:checkbox';
    }

    /**
     * @private
     * @param {Element} element
     * @returns {boolean}
     */
    isFrameworkRadio(element) {
        return element.localName === 'm:radio';
    }

    /**
    * @private
    * @param {Element} element
    * @returns {boolean}
    */
    isShortFrontletTag(element) {
        return element.localName == 'm:frontlet' || element.localName == 'm:frontlet';
    }

    /**
     * @private
     * @param {Element} frameworkCheckbox
     * @returns {Element}
     */
    replaceFrameworkCheckboxByHtml(frameworkCheckbox) {
        return this.replaceFrameworkElementByHtml(frameworkCheckbox, 'input', { type: 'checkbox' });
    }

    /**
     * @private
     * @param {Element} frameworkCheckbox
     * @returns {Element}
     */
    replaceFrameworkTextareaByHtml(frameworkTextarea) {
        return this.replaceFrameworkElementByHtml(frameworkTextarea, 'textarea');
    }

    /**
     * @private
     * @param {Element} frameworkRadio
     * @returns {Element}
     */
    replaceFrameworkRadioByHtml(frameworkRadio) {
        return this.replaceFrameworkElementByHtml(frameworkRadio, 'input', { type: 'radio' });
    }



    /**
     * Replaces a framework element by a valid HTML element.
     * Optionally sets additional attributes (e.g. type).
     * @param {Element} frameworkElement 
     * @param {string} elementName 
     * @param {Object} [additionalAttributes]
     * @returns {Element}
     */
    replaceFrameworkSelectByHtml(frameworkSelect) {
        return this.replaceFrameworkElementByHtml(frameworkSelect, 'select');
    }

    /**
    * @private
    * @param {string} varName 
    * @param {string} array key for array to iterate
    */
    createForeach(varName, array) {
        var foreach = document.createElement('m:foreach');
        foreach.setAttribute('var', varName);
        foreach.setAttribute('array', array);
        return foreach;
    }

    replaceMessageAttributeByChildMessageElement(element) {
        var message = createElement('m:message'); // TODO Nur "for" im message Tag
        message.setAttribute('message-for', element.getAttribute('m:message-for'));
        element.removeAttribute('m:message');
        this.domAccessor.insertChild(element, message);
        return message;
    }

    replaceFrameworkLinkByHtml(frameworkLink) {
        return this.replaceFrameworkElementByHtml(frameworkLink, 'a');
    }
    /**
    * 
    * @param {Element} frameworkForm
    * @returns {Element} 
    */
    replaceFrameworkFormTagByHtml(frameworkForm) {
        return this.replaceFrameworkElementByHtml(frameworkForm, 'form');
    }

    replaceFrameworkInputByHtml(frameworkInput) {
        return this.replaceFrameworkElementByHtml(frameworkInput, 'input');
    }

    replaceFrameworkSubmitByHtml(frameworkSubmit) {
        const submit = this.replaceFrameworkElementByHtml(frameworkSubmit, 'button');
        if (!submit.getAttribute('type')) {
            submit.setAttribute('type', 'submit');
        }
        return submit;
    }
    replaceFrameworkButtonByHtml(frameworkButton) {
        return this.replaceFrameworkElementByHtml(frameworkButton, 'button');
    }

    replaceFrameworkFrontletContainerByFrontletContainer(frameworkContainer) {
        return this.replaceFrameworkElementByHtml(frameworkContainer, 'm:frontlet-container');
    }

    /**
     * Replaces a framework element by a valid HTML element.
     * Optionally sets additional attributes (e.g. type).
     * @param {Element} frameworkElement 
     * @param {string} elementName 
     * @param {Object} [additionalAttributes]
     * @returns {Element}
     */
    replaceFrameworkElementByHtml(frameworkElement, elementName, additionalAttributes = {}) {
        var element = document.createElement(elementName);
        for (var attrName of frameworkElement.getAttributeNames()) {
            var attrValue = frameworkElement.getAttribute(attrName);
            switch (attrName) {
                case 'page':
                case 'binding':
                case 'foreach':
                case 'repeat':
                case 'target-container':
                case 'parameters':
                case 'action':
                case 'onchange-action':
                case 'selection-class':
                case 'selection-group':
                    element.setAttribute('m:' + attrName, attrValue);
                    break;
                case 'frontlet':
                    element.setAttribute('m:frontlet', attrValue);
                    break;
                case 'frontlet':
                    element.setAttribute('m:frontlet', attrValue);
                    break;
                case 'default-frontlet':
                    element.setAttribute('default-frontlet', attrValue);
                    break;
                default:
                    element.setAttribute(attrName, attrValue);
            }
        }
        // Set additional attributes (e.g. type for checkbox/radio)
        for (const [key, value] of Object.entries(additionalAttributes)) {
            element.setAttribute(key, value);
        }
        this.domAccessor.replaceElement(frameworkElement, element);
        for (var child of nodeListToArray(frameworkElement.childNodes)) {
            frameworkElement.removeChild(child);
            element.appendChild(child);
        }
        return element;
    }

    /**
     * Creates a meak-if-tag and wraps the element with it
     * 
     * @private
     * @param {Element} element 
     * @returns 
     */
    surroundWithIfTag(element) {
        var ifTag = createElement('m:if');
        ifTag.setAttribute('condition', element.getAttribute('m:if'));
        this.domAccessor.insertParent(element, ifTag);
        element.removeAttribute('m:if'); // Otherwise endless recursion
        return element;
    }


    surroundWithStorageBindingTag(element) {
        const storeBindingTag = createElement('m:storage-binding');
        const storeName = element.getAttribute('m:storage-binding');
        this.validateStoreName(storeName);
        storeBindingTag.setAttribute('store', storeName);
        this.domAccessor.insertParent(element, storeBindingTag);
        element.removeAttribute('m:storage-binding');
        return element;
    }


    validateStoreName(storeName) {
        const validStoreNames = ['localStorage', 'sessionStorage','clientState'];
        if (!validStoreNames.includes(storeName)) {
            throw new Error(`Unsupported store name: ${storeName}`);
        }
    }



    /**
    * Creates a meak-foreach-tag and appends as a child of the
    * given element.
    * 
    * @private
    * @param {Element} element 
    */
    embedForeachTag(element) {
        var arr = doSplit(element.getAttribute('m:foreach'), ':');
        var foreach = this.createForeach(arr[0], arr[1]);
        this.domAccessor.insertChild(element, foreach);
        element.removeAttribute('m:foreach');// Otherwise endless recursion
        return foreach;
    }

    /**
    * 
    * Creates a meak-foreach-tag and append the element as a child.
    * @private
    * @param {Element} element 
    */
    surroundWithForeachTag(element) {
        var arr = doSplit(element.getAttribute('m:repeat'), ':');
        var foreach = this.createForeach(arr[0], arr[1]);
        this.domAccessor.insertParent(element, foreach);
        element.removeAttribute('m:repeat'); // Otherwise endless recursion
    }


    /**
     * Wraps the content of the given element with a m:if tag.
     * @param {Element} element 
     */
    wrapContentWithIfTag(element) {
        var ifTag = createElement('m:if');
        ifTag.setAttribute('condition', element.getAttribute('m:if'));
        var childArray = nodeListToArray(element.childNodes);
        for (var child of childArray) {
            element.removeChild(child);
            ifTag.appendChild(child);
        }
        element.appendChild(ifTag);
        element.removeAttribute('m:if');
    }


    /**
     * @private
     * @param {Element} foreach 
     */
    initializeFrontletContainerByAttribute(element) {
        var id = element.getAttribute('m:frontlet-container') || element.getAttribute('m:frontlet-container');
        var container = createElement('m:frontlet-container');
        container.setAttribute('container-id', id);
        var defaultFrontlet = element.getAttribute('m:default-frontlet') || element.getAttribute('m:default-frontlet');
        if (defaultFrontlet) {
            container.setAttribute('default-frontlet', defaultFrontlet);
        }
        this.domAccessor.insertChild(element, container);
        var scrollToTop = element.getAttribute('m:scroll-to-top');
        if (scrollToTop) {
            container.setAttribute('scroll-to-top', scrollToTop);
        }
        return container;
    }

    /**
    * Create container by short frontlet tag
    * <p>
    * e.g. &lt;m:frontlet" name="navi"/&gt;
    *
    * @private
    * @param {Element} element
    */
    initializeFrontletContainerByShortFrontletTag(element) {
        var frontletId = element.getAttribute('name');
        var container = createElement('m:frontlet-container');
        container.setAttribute('default-frontlet', frontletId);

        this.domAccessor.insertChild(element, container);
        var scrollToTop = element.getAttribute('scroll-to-top');
        if (scrollToTop) {
            container.setAttribute('scroll-to-top', scrollToTop);
        }
        return container;

    }

    /**
     * Replaces an element with m:include attribute by an m:include tag
     * @private
     * @param {Element} element 
     */
    replaceIncludeAttributeByTag(element) {
        var key = element.getAttribute('m:include');
        var includeTag = createElement('m:include');
        includeTag.setAttribute('name', key);
        this.domAccessor.insertChild(element, includeTag);
        return includeTag;
    }

}
