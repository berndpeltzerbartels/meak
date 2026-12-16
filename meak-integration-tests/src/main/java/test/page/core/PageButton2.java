package test.page.core;

import lombok.Getter;
import dev.meak.ModelData;
import dev.meak.Page;

@Getter
@Page("/pageButton2.html")
class PageButton2 {

    private int invocations;

    @ModelData("title")
    String title() {
        invocations++;
        return "PageButton2";
    }

    @ModelData("button2Content")
    String button2Content() {
        return "Go back to PageButton1";
    }
}
