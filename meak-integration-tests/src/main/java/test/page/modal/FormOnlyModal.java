package test.page.modal;

import dev.meak.FormData;
import dev.meak.Modal;
import dev.meak.ModalParameter;

@Modal("/modal-integration/form-only")
class FormOnlyModal {

    @FormData("edit")
    EditModal.EditForm edit(@ModalParameter("source") String source) {
        return new EditModal.EditForm(source);
    }
}
