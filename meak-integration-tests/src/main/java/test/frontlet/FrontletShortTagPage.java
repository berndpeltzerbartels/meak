package test.frontlet;

import lombok.RequiredArgsConstructor;
import lombok.Setter;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/frontletShortTagPage.html")
@Setter
@RequiredArgsConstructor
class FrontletShortTagPage {
    private String frontletId;

    @ModelData("frontletId")
    String frontletId() {
        return frontletId;
    }
}
