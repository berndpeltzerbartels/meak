package test.frontlet;

import lombok.RequiredArgsConstructor;
import dev.meak.ModelData;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;

@Frontlet
@RequiredArgsConstructor
class SimpleObjectDetailsFrontlet {

    private final SimpleObjectService simpleObjectService;

    @ModelData("simpleObject")
    SimpleObject simpleObject(@FrontletParameter("id") Integer id) {
        return simpleObjectService.getById(id);
    }

}
