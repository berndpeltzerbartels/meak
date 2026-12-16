package test.page.refresh;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/matchSummary.html")
class MatchSummaryPage {

    @ModelData("summary")
    String summary() {
        return "Match summary";
    }
}
