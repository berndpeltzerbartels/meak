package test.page.core;

import lombok.Getter;
import dev.meak.ModelData;
import dev.meak.Page;

@Getter
@Page("/pageLink1.html")
class PageLink1 {

    private int invocations;

    @ModelData("title")
    String title() {
        invocations++;
        return "PageLink1";
    }

    @ModelData("link1Content")
    String link1Content() {
        return "Link to PageLink2";
    }
}
