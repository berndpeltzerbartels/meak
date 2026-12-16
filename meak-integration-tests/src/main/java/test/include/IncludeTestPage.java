package test.include;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/include-test.html")
public class IncludeTestPage {

    @ModelData("message")
    public String getMessage() {
        return "Hello from Page";
    }
}
