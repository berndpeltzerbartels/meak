package test.frontlet.title;

import dev.meak.Title;
import dev.meak.Frontlet;

@Frontlet
public class TitleFrontlet {

    @Title
    String getTitle() {
        return "Mein neuer Titel";
    }

}
