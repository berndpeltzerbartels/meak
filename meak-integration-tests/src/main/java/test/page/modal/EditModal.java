package test.page.modal;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModalParameter;
import dev.meak.ModelData;
import dev.meak.Modal;
import dev.meak.ModalResponse;
import dev.meak.validation.Mandatory;
import dev.meak.validation.ValidationFailedException;

@Modal("/modal-integration/edit")
class EditModal {

    private final ModalIntegrationService service;

    EditModal(ModalIntegrationService service) {
        this.service = service;
    }

    @ModelData("modalSource")
    String modalSource(@ModalParameter("source") String source) {
        service.modalLoaded(source);
        return source;
    }

    @FormData("edit")
    EditForm edit(@ModalParameter("source") String source) {
        return new EditForm(source);
    }

    @Action
    ModalResponse save(@FormData("edit") EditForm form) {
        if ("reserved".equals(form.value())) {
            throw new ValidationFailedException("value", "validation.invalid");
        }
        service.save(form.value());
        return ModalResponse.close().reloadParent();
    }

    record EditForm(@Mandatory String value) {
    }
}
