package test.page.forms;


import lombok.RequiredArgsConstructor;
import dev.meak.*;

@Page("/simpleObject/new.html")
@HtmlFile("SimpleObjectForm.html")
@RequiredArgsConstructor
class SimpleObjectNewController {

    private final SimpleObjectService simpleObjectService;

    @FormData("formObject")
    SimpleObject simpleObject() {
        return new SimpleObject(1, "Simple Object", "p1", "p2");
    }

    @Action("save")
    PageResponse save(@FormData("formObject") SimpleObject simpleObject) {
        simpleObjectService.save(simpleObject);
        return PageResponse.of(SimpleObjectDetails.class, "id", simpleObject.getId());
    }

}
