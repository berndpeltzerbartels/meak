class ModalManager {

    constructor(frontlets, initializer, tagHandlers) {
        this.frontlets = frontlets;
        this.initializer = initializer;
        this.tagHandlers = tagHandlers;
        this.current = undefined;
        this.counter = 0;
    }

    open(modal, parameters, parentContainerHandler) {
        return PageController.enqueue(() => this.openNow(modal, parameters, parentContainerHandler));
    }

    openNow(modal, parameters, parentContainerHandler) {
        const modalId = app.client.config.getFrontletId(modal);
        const modalParameters = mergeObjects(urlParameters(modal), parameters || {});
        if (!this.current) {
            this.current = this.createModal(parentContainerHandler);
        } else {
            this.current.parentContainerHandler = parentContainerHandler;
        }
        this.current.containerHandler.modalParameters = modalParameters;
        return Promise.resolve(this.current.containerHandler.showFrontlet(
            modalId,
            new FrontletState(app.pageController.resolvedURL, {}, modalParameters)
        )).then(() => {
            if (this.current) {
                this.current.overlay.classList.add('meak-modal-open');
                this.current.overlay.removeAttribute('hidden');
            }
        });
    }

    handleActionResponse(response, parentContainerHandler) {
        return PageController.enqueueAction(response, () => this.handleActionResponseNow(response, parentContainerHandler));
    }

    handleActionResponseNow(response, parentContainerHandler) {
        if (response.actionProcessing === 'PAGE') {
            this.close();
            return app.pageController.handleActionResponseNow(response);
        }
        if (response.nextModalId) {
            const parent = this.current ? this.current.parentContainerHandler : parentContainerHandler;
            return this.openFromResponse(response, parent);
        }
        let promise = Promise.resolve();
        if (response.closeModal) {
            const parent = this.current ? this.current.parentContainerHandler : parentContainerHandler;
            this.close();
            updateStores(response);
            if (response.reloadModalParent) {
                promise = this.reloadParent(parent);
            }
        } else {
            if (this.current && response.modalParameters) {
                this.current.containerHandler.modalParameters = mergeObjects(this.current.containerHandler.modalParameters || {}, response.modalParameters);
            }
            updateStores(response);
        }
        return promise;
    }

    reloadParent(parentContainerHandler) {
        if (parentContainerHandler) {
            return parentContainerHandler.refresh(parentContainerHandler.data);
        }
        return app.pageController.handleUpdateEventNow();
    }

    openFromResponse(response, parentContainerHandler) {
        if (!this.current) {
            this.current = this.createModal(parentContainerHandler);
        } else {
            this.current.parentContainerHandler = parentContainerHandler;
        }
        this.current.containerHandler.modalParameters = response.modalParameters || {};
        response.nextFrontletId = response.nextModalId;
        return Promise.resolve(this.current.containerHandler.handleActionResponseNow(response)).then(() => {
            if (this.current) {
                this.current.overlay.classList.add('meak-modal-open');
                this.current.overlay.removeAttribute('hidden');
            }
        });
    }

    close() {
        if (!this.current) {
            return;
        }
        if (this.current.overlay.parentNode) {
            this.current.overlay.parentNode.removeChild(this.current.overlay);
        }
        if (this.current.containerHandler) {
            this.current.containerHandler.dispose();
        }
        // The pooled frontlet has been detached. Only the disposable shell remains.
        this.tagHandlers.unmapTree(this.current.overlay);
        this.current = undefined;
    }

    createModal(parentContainerHandler) {
        const overlay = document.createElement('div');
        overlay.className = 'meak-modal-backdrop';
        overlay.setAttribute('hidden', 'hidden');

        const shell = document.createElement('div');
        shell.className = 'meak-modal-shell';
        shell.setAttribute('role', 'dialog');
        shell.setAttribute('aria-modal', 'true');

        const closeButton = document.createElement('button');
        closeButton.setAttribute('type', 'button');
        closeButton.className = 'meak-modal-close';
        closeButton.setAttribute('aria-label', 'Close');
        closeButton.innerHTML = '&times;';
        closeButton.addEventListener('click', event => {
            event.preventDefault();
            PageController.enqueue(() => {
                if (this.current && this.current.overlay === overlay) this.close();
            });
        });

        const container = document.createElement('m:frontlet-container');
        container.setAttribute('container-id', '__meak-modal-' + (++this.counter));
        container.className = 'meak-modal-content';

        shell.appendChild(closeButton);
        shell.appendChild(container);
        overlay.appendChild(shell);
        document.body.appendChild(overlay);

        this.initializer.initialize(overlay);
        const containerHandler = this.tagHandlers.getHandler(container);
        return {
            overlay: overlay,
            container: container,
            containerHandler: containerHandler,
            parentContainerHandler: parentContainerHandler
        };
    }
}
