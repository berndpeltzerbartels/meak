package test.page.refresh;

import dev.meak.ModelData;
import dev.meak.RefreshOnUpdateEvents;
import dev.meak.Frontlet;

@Frontlet
@RefreshOnUpdateEvents({"score-updated", "minutes-updated"})
class ScoreBoard {

    private int homeGoals = 0;
    private int awayGoals = 0;
    private int minutes = 0;

    void setScore(int homeGoals, int awayGoals) {
        this.homeGoals = homeGoals;
        this.awayGoals = awayGoals;
    }

    void setMinutes(int minutes) {
        this.minutes = minutes;
    }

    @ModelData("homeGoals")
    int getHomeGoals() {
        return homeGoals;
    }

    @ModelData("awayGoals")
    int getAwayGoals() {
        return awayGoals;
    }

    @ModelData
    int minutes() {
        return minutes;
    }

}
