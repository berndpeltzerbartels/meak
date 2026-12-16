package test.page.core;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.QueryParameter;

@Page("/linkWithParamPage2.html")
class LinkWithParamPage2 {

    @ModelData("title")
    String title(@QueryParameter("title") String title) {
        return "The title is '" + title + "'";
    }
}
