package test.frontlet;

import dev.meak.ModelData;
import dev.meak.Frontlet;

import java.util.List;

@Frontlet
class PushFrontlet2 {

    @ModelData("items")
    List<PushItem> items() {
        return List.of(new PushItem(1, "item1"), new PushItem(2, "item2"));
    }
}
