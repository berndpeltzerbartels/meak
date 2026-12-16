package test.page.forms.syntax;

import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;

import java.util.List;

@Page("/attributeFormSyntax.html")
class AttributeFormSyntaxPage {

    private final FrameworkFormSyntaxService service;

    AttributeFormSyntaxPage(FrameworkFormSyntaxService service) {
        this.service = service;
    }

    @FormData("form")
    public FrameworkFormSyntaxModel form() {
        return service.form();
    }

    @ModelData
    public List<FrameworkFormSyntaxOption> categories() {
        return FrameworkFormSyntaxOptions.categories();
    }

    @Action
    public void save(@FormData("form") FrameworkFormSyntaxModel form,
                     @ActionParameter("submitMode") String submitMode) {
        service.save(form, submitMode);
    }
}
