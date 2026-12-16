package dev.meak.auth;

import dev.meak.ModelData;
import dev.meak.Page;

@Page("/test.html")
class TestPage1 {
    @ModelData("message")
    String getMessage() {
        return "Success";
    }
}
