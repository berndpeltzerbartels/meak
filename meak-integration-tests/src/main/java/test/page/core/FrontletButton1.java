package test.page.core;

import lombok.Getter;
import dev.meak.ModelData;
import dev.meak.Frontlet;

@Getter
@Frontlet
class FrontletButton1 {

    private int invocations;

    @ModelData("content")
    String content() {
        invocations++;
        return "Frontlet 1 Content";
    }
}
