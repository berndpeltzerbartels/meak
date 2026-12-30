package test.page.refresh;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.RefreshOnUpdateEvents;

@Page("/matchPage.html")
@RefreshOnUpdateEvents("score-updated")
class MatchPage {

    record Prediction(String team, String goals) {}
    String team = "Home";

    @dev.meak.FormData("prediction")
    Prediction prediction() { return new Prediction(team, "0"); }

    @ModelData("matchTitle")
    String getMatchTitle() {
        return "Home FC vs. Away United";
    }
}
