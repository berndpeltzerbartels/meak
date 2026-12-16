package test.page.forms.upload;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/file-upload.html")
class FileUploadPage {

    @FormData("upload")
    FileUploadForm upload() {
        return new FileUploadForm();
    }

    @Action("save")
    @ModelData("result")
    @FormData("upload")
    String save(@FormData("upload") FileUploadForm form) {
        return form.getDescription() + ":" + form.getAttachment().getFileName() + ":" + form.getAttachment().getUtf8Text();
    }
}
