package test.page.players;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.NullAllowed;
import dev.meak.RefreshOnUpdateEvents;
import dev.meak.SessionStorage;
import dev.meak.ToastMessages;
import dev.meak.UserId;

@Page("/players.html")
@RefreshOnUpdateEvents("turn")
class PlayerPage {
    int turn;

    static class Seen {
        int turn;
    }

    @ModelData("view")
    String view(@UserId String player, @SessionStorage("game") @NullAllowed String game,
                @SessionStorage("seen") Seen seen, ToastMessages messages) {
        if (turn > seen.turn) {
            messages.show("Your turn");
            seen.turn = turn;
        }
        return player + "/" + game + "/" + turn;
    }

    @Action
    @SessionStorage("game")
    String choose(@UserId String player) {
        return player + " game";
    }
}
