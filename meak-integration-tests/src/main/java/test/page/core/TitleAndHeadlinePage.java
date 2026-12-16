package test.page.core;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/titleAndHeadline.html")
class TitleAndHeadlinePage {

    @ModelData("data")
    TitleAndHeadlineData titleAndHeadlineData() {
        return new TitleAndHeadlineData("title", "headline");
    }
}
