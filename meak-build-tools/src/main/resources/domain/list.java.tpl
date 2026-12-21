import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.Frontlet;
import dev.meak.ModelData;
import java.util.List;

@Frontlet
public class @name@ListFrontlet {
    private final @name@Service service;

    public @name@ListFrontlet(@name@Service service) {
        this.service = service;
    }

    @ModelData("items")
    public List<@name@> items() {
        return service.all();
    }

    @Action("delete")
    public void delete(@ActionParameter("id") @id@ id) {
        service.delete(id);
    }
}
