package test.frontlet.action;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Frontlet;

@Frontlet("ActionFormFrontlet")
@RequiredArgsConstructor
public class ActionFormFrontlet {

    @ModelData("form")
    public ActionFormModel getModel() {
        return new ActionFormModel();
    }

    @Action("submit")
    public Class<?> submit(@FormData("form") ActionFormModel model) {
        return switch (model.getValue()) {
            case "1" -> // Stay here
                    null;
            case "2" -> // Another Frontlet
                    AnotherFrontlet.class;
            case "3" -> // Another Page
                    AnotherPage.class;
            default -> null;
        };
    }
}