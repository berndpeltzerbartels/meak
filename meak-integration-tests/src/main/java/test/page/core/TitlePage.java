package test.page.core;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/title.html")
class TitlePage {

    @ModelData("titleText")
    String title() {
        return "Hello ! I am the title";
    }

}
