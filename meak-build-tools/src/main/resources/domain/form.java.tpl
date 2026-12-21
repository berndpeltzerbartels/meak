import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.FrontletResponse;

@Frontlet
class @name@FormFrontlet {
    private final @name@Service service;

    @name@FormFrontlet(@name@Service service) {
        this.service = service;
    }

    @FormData("@key@")
    @name@Form form(@FrontletParameter("id") @id@ id) {
        return service.form(id);
    }

    @Action("save")
    FrontletResponse save(@FrontletParameter("id") @id@ id, @FormData("@key@") @name@Form form) {
        service.save(id, form);
        return new FrontletResponse(@name@ListFrontlet.class);
    }

    @Action("cancel")
    FrontletResponse cancel() {
        return new FrontletResponse(@name@ListFrontlet.class);
    }
}
