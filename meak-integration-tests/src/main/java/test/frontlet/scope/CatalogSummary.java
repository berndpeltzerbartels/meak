package test.frontlet.scope;

import dev.meak.Action;
import dev.meak.Frontlet;
import dev.meak.RefreshOnUpdateEvents;

@Frontlet
@RefreshOnUpdateEvents("summary-updated")
class CatalogSummary {
    @Action
    void refresh() {
    }
}
