package test.api.shop;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;

import java.util.List;

@Page("/choices.html")
public class MultipleChoicePage {
    public record Selection(List<String> codes) {}
    public Selection saved;

    @FormData("selection")
    Selection selection() {
        return new Selection(List.of("a", "c"));
    }

    @Action("save")
    void save(@FormData("selection") Selection selection) {
        saved = selection;
    }
}
