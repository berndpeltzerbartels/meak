package test.frontlet.instances;

import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.ModelData;
import dev.meak.RefreshOnUpdateEvents;

import java.util.HashMap;
import java.util.Map;

@Frontlet
@RefreshOnUpdateEvents("item-updated")
class RepeatedItemFrontlet {

    private final Map<Integer, Integer> loadCounts = new HashMap<>();

    @ModelData
    String itemText(@FrontletParameter("itemId") Integer itemId) {
        var loadCount = loadCounts.merge(itemId, 1, Integer::sum);
        return itemId + ":" + loadCount;
    }
}
