package test.page.core;

import lombok.Getter;
import dev.meak.ModelData;
import dev.meak.Page;

@Getter
@Page("/frontletButtonPage.html")
class FrontletButtonPage {

    private int invocations;

    @ModelData("title")
    String title() {
        invocations++;
        return "Frontlet Button Test";
    }
}
