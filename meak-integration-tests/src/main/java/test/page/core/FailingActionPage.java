package test.page.core;

import dev.meak.Action;
import dev.meak.Page;

@Page("/failing-action.html")
public class FailingActionPage {
    @Action
    public void fail() {
        throw new IllegalArgumentException("Observation is missing");
    }
}
