import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.Frontlet;
import dev.meak.ModelData;
import java.util.List;

@Frontlet
class @name@ListFrontlet {
    private final @name@Service service;

    @name@ListFrontlet(@name@Service service) {
        this.service = service;
    }

    @ModelData("items")
    List<@name@> items() {
        return service.all();
    }

    @Action("delete")
    void delete(@ActionParameter("id") @id@ id) {
        service.delete(id);
    }
}
