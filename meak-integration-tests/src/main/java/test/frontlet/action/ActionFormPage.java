package test.frontlet.action;

import lombok.RequiredArgsConstructor;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/actionFormPage.html")
@RequiredArgsConstructor
public class ActionFormPage {
    @ModelData("frontletId")
    public String frontletId() {
        return "ActionFormFrontlet";
    }
}