package test.page.forms;

import lombok.RequiredArgsConstructor;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;

@Page("/simpleObject/{id}.html")
@RequiredArgsConstructor
class SimpleObjectDetails {

    private final SimpleObjectService simpleObjectService;

    @ModelData("simpleObject")
    SimpleObject simpleObject(@PathVariable("id") Integer id) {
        return simpleObjectService.getById(id);
    }

}
