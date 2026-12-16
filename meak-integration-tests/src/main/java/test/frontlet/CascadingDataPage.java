package test.frontlet;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/cascadingData.html")
class CascadingDataPage {

    @ModelData("data1")
    String data() {
        return "1";
    }

}
