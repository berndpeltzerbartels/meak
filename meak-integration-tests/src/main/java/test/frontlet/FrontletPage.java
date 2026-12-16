package test.frontlet;

import lombok.RequiredArgsConstructor;
import lombok.Setter;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/frontletPage.html")
@Setter
@RequiredArgsConstructor
class FrontletPage {
    private String frontletId;

    @ModelData("frontletId")
    String frontletId() {
        return frontletId;
    }
}
