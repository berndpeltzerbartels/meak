/**
 * @class PageLinkHandlerBase
 * @extends {TagHandler}
 * @package classes/handler
 * @access public
 * @description Base class for handling links to pages.
 * 
 * @property {String} type
 * @property {Object} parameters
 * @property {String} targetPageUrl
 * @property {String} targetFrontletUrl
 * @property {String} targetContainerId
 */
class PageLinkHandlerBase extends TagHandler {

    /**
     * 
     * @param {Element} element 
     */
    constructor(element) {
        super(element);
        this.type = 'page-link-handler-base';
        this.parameters = {};
        this.targetPageUrl = undefined;
        this.targetFrontletUrl = undefined;
        this.targetContainerId = undefined;
        element.addEventListener('click', event => {
            event.preventDefault();
            return Promise.resolve(this.onClick(event)).catch(error => handleError(error));
        });
    }

    /**
     * @public
     * @param {Data} data 
     */
    refresh(data) {
        this.data = data;
        this.parameters = {};
        const descendantPromise = this.refreshDescendantHandlers(data); // attributes might have variables !
        this.targetPageUrl = this.tag.getAttribute('m:page');
        this.targetFrontletUrl = this.tag.getAttribute('m:frontlet');
        this.targetContainerId = this.tag.getAttribute('m:target-container');
        return descendantPromise;
    }
    
    /**
     * 
     * @param {String} name 
     * @param {String} value 
     */
    addParameter(name, value) {
        this.parameters[name] = value;
    }


    /**
     * @public
     * @param {Event} e 
     * @returns {Promise<void>} 
     */
    onClick(e) {
        return displayPageForUrl(appendQueryParameters(this.targetPageUrl, this.parameters));
    }

    asString() {
        return 'PageLink';
    }


}
