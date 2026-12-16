package test.page.core;

import lombok.Getter;
import dev.meak.ModelData;
import dev.meak.Page;

@Getter
@Page("/pageButton1.html")
class PageButton1 {

    private int invocations;

    @ModelData("title")
    String title() {
        invocations++;
        return "PageButton1";
    }

    @ModelData("button1Content")
    String button1Content() {
        return "Go to PageButton2";
    }
}
