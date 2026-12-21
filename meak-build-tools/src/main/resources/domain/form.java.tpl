import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.FrontletResponse;

@Frontlet
public class @name@FormFrontlet {
    private final @name@Service service;

    public @name@FormFrontlet(@name@Service service) {
        this.service = service;
    }

    @FormData("@key@")
    public @name@Form form(@FrontletParameter("id") @id@ id) {
        return service.form(id);
    }

    @Action("save")
    public FrontletResponse save(@FrontletParameter("id") @id@ id, @FormData("@key@") @name@Form form) {
        service.save(id, form);
        return new FrontletResponse(@name@ListFrontlet.class);
    }

    @Action("cancel")
    public FrontletResponse cancel() {
        return new FrontletResponse(@name@ListFrontlet.class);
    }
}
