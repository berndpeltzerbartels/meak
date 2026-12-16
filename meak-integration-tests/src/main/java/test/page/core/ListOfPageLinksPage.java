package test.page.core;


import lombok.Setter;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/listOfLinks.html")
class ListOfPageLinksPage {

    @Setter
    private Link[] links;

    @ModelData("links")
    Link[] links() {
        return links;
    }

}
