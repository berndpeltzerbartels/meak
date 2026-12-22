class GlobalMessageTagHandler extends TagHandler {

    constructor(tag) {
        super(tag);
    }

   refresh(data) {
       const form = this.findParentFormHandler();
       if (!form) {
           throw new Error('<m:global-messages/> displays validation messages for one form. Place it inside <m:form binding="..."> or <form m:binding="...">.');
       }
       form.onGlobalMessageHandlerRefreshed(this);
   }

   refreshValidatorMessages(validatorMessages) {
        const messages = validatorMessages.globalMessages;
        if (messages.length > 0) {
            const ul = document.createElement('ul');
            ul.classList.add('error');
            for (const message of messages) {
                const li = document.createElement('li');
                li.classList.add('error');
                li.innerText = message;
                ul.appendChild(li);
            }
            this.tag.appendChild(ul);
        }
   }


   reset() {
       while (this.tag.firstChild) {
           this.tag.removeChild(this.tag.firstChild);
       }
   }
}
