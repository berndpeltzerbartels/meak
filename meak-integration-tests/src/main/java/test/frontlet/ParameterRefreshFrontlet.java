package test.frontlet;

import dev.meak.*;

@Frontlet
@RefreshOnUpdateEvents({"area-updated", "page-updated"})
class ParameterRefreshFrontlet {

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
