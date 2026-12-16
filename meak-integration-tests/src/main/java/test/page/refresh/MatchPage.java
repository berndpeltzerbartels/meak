package test.page.refresh;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.RefreshOnUpdateEvents;

@Page("/matchPage.html")
@RefreshOnUpdateEvents("score-updated")
class MatchPage {

    @ModelData("matchTitle")
    String getMatchTitle() {
        return "Home FC vs. Away United";
    }
}
