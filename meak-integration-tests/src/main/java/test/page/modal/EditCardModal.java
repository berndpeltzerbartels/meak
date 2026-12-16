package test.page.modal;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Modal;
import dev.meak.ModalResponse;
import dev.meak.ModalParameter;
import dev.meak.validation.Mandatory;

@Modal("/modal-integration/card/{card}/edit")
class EditCardModal {

    private final ModalIntegrationService service;

    EditCardModal(ModalIntegrationService service) {
        this.service = service;
    }

    @FormData("cardForm")
    CardForm cardForm() {
        return new CardForm("");
    }

    @Action
    ModalResponse save(@ModalParameter("card") String card, @FormData("cardForm") CardForm form) {
        service.saveCardValue(card, form.value());
        return ModalResponse.close().reloadParent();
    }

    record CardForm(@Mandatory String value) {
    }
}
