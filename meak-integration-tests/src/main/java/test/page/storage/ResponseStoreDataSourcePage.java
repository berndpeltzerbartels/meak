package test.page.storage;

import dev.meak.Action;
import dev.meak.FrontletResponse;
import dev.meak.Page;
import dev.meak.PageResponse;
import dev.meak.PageUrlResponse;

@Page("/response-store-data.html")
class ResponseStoreDataSourcePage {

    static final String LOCAL_KEY = "responseLocal";
    static final String SESSION_KEY = "responseSession";
    static final String CLIENT_KEY = "responseClient";

    @Action("page")
    PageResponse page() {
        return withStoreData(new PageResponse(ResponseStoreDataTargetPage.class), "page");
    }

    @Action("url")
    PageUrlResponse url() {
        return withStoreData(new PageUrlResponse("/response-store-data-target.html"), "url");
    }

    @Action("frontlet")
    FrontletResponse frontlet() {
        return withStoreData(new FrontletResponse(ResponseStoreDataFrontlet.class)
                .targetContainer("target"), "frontlet");
    }

    private PageResponse withStoreData(PageResponse response, String prefix) {
        return response
                .localStorage(LOCAL_KEY, prefix + "-local")
                .sessionStorage(SESSION_KEY, prefix + "-session")
                .clientState(CLIENT_KEY, prefix + "-client");
    }

    private PageUrlResponse withStoreData(PageUrlResponse response, String prefix) {
        return response
                .localStorage(LOCAL_KEY, prefix + "-local")
                .sessionStorage(SESSION_KEY, prefix + "-session")
                .clientState(CLIENT_KEY, prefix + "-client");
    }

    private FrontletResponse withStoreData(FrontletResponse response, String prefix) {
        return response
                .localStorage(LOCAL_KEY, prefix + "-local")
                .sessionStorage(SESSION_KEY, prefix + "-session")
                .clientState(CLIENT_KEY, prefix + "-client");
    }
}
