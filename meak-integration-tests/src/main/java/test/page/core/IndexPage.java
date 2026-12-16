package test.page.core;

import lombok.Getter;
import dev.meak.ModelData;
import dev.meak.Page;

@Getter
@Page("/index.html")
public class IndexPage {

    private int invocations;

    @ModelData("title")
    String title() {
        invocations++;
        return "Index";
    }
}
