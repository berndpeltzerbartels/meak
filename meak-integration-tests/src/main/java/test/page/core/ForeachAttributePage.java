package test.page.core;

import dev.meak.ModelData;
import dev.meak.Page;

import java.util.List;

@Page("/foreachAttribute.html")
class ForeachAttributePage {

    @ModelData("items")
    List<String> items() {
        return List.of("Item1", "Item2", "Item3");
    }
}
