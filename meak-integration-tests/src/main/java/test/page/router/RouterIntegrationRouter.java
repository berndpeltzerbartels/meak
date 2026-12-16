package test.page.router;

import dev.meak.PageResponse;
import dev.meak.PathVariable;
import dev.meak.QueryParameter;
import dev.meak.Route;
import dev.meak.Router;

@Router("/router")
class RouterIntegrationRouter {

    @Route("/string/{id}.html")
    String stringTarget(@PathVariable("id") String id, @QueryParameter("tab") String tab) {
        return "/router-target/" + id + ".html?tab=" + tab;
    }

    @Route("/page-response/{id}.html")
    PageResponse pageResponseTarget(@PathVariable("id") String id, @QueryParameter("tab") String tab) {
        return PageResponse.of(RouterTargetPage.class, "id", id)
                .queryParameter("tab", tab);
    }
}
