package test.page.modal;

import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.ModalResponse;
import dev.meak.Page;

@Page("/modal-integration.html")
class ModalIntegrationPage {

    private final ModalIntegrationService service;

    ModalIntegrationPage(ModalIntegrationService service) {
        this.service = service;
    }

    @ModelData
    int pageVersion() {
        return service.pageVersion();
    }

    @ModelData
    String savedValue() {
        return service.savedValue();
    }

    @FormData("parent")
    ParentForm parentForm() {
        return new ParentForm(service.savedValue());
    }

    @Action
    ModalResponse openFromAction() {
        return ModalResponse.open(EditModal.class).parameter("source", "action");
    }

    @Action
    ModalResponse openFromParameter(@ActionParameter("source") String source) {
        return ModalResponse.open(EditModal.class).parameter("source", source);
    }

    @Action
    ModalResponse openFormOnlyModalFromParameter(@ActionParameter("source") String source) {
        return ModalResponse.open(FormOnlyModal.class).parameter("source", source);
    }

    record ParentForm(String value) {
    }

    @Frontlet("ModalCard")
    static class ModalCard {

        private final ModalIntegrationService service;

        ModalCard(ModalIntegrationService service) {
            this.service = service;
        }

        @ModelData("card")
        String card(@FrontletParameter("card") String card) {
            return card;
        }

        @ModelData("cardValue")
        String cardValue(@FrontletParameter("card") String card) {
            return service.cardValue(card);
        }

        @ModelData("cardVersion")
        int cardVersion(@FrontletParameter("card") String card) {
            return service.cardVersion(card);
        }
    }
}
