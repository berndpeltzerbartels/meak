package test.page.core;

import lombok.Getter;
import dev.meak.ModelData;
import dev.meak.Page;

@Getter
@Page("/pageLink2.html")
class PageLink2 {

    private int invocations;

    @ModelData("title")
    String title() {
        invocations++;
        return "PageLink2";
    }
}
