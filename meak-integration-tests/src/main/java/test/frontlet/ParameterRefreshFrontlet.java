package test.frontlet;

import dev.meak.*;

import java.util.List;
import java.util.function.Supplier;

@Frontlet
@RefreshOnUpdateEvents({"area-updated", "page-updated"})
class ParameterRefreshFrontlet {

    Supplier<List<String>> stops = () -> List.of("Holstenstraße");

    @ModelData("stops")
    List<String> stops() {
        return stops.get();
    }

    @ModelData("area")
    String area(@FrontletParameter("area") @NullAllowed String area) {
        return area == null ? "all" : area;
    }

    @Action
    void stay() {
    }

    @Action
    FrontletResponse reopen() {
        return new FrontletResponse(ParameterRefreshFrontlet.class);
    }

    @Action
    FrontletResponse parameters() {
        return new FrontletResponse().frontletParameter("area", "Nord");
    }

    @Action
    FrontletResponse select() {
        return new FrontletResponse(ParameterRefreshFrontlet.class, "finder")
                .frontletParameter("area", "Altona");
    }
}
