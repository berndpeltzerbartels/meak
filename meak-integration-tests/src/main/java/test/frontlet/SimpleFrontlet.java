package test.frontlet;

import dev.meak.ModelData;
import dev.meak.Frontlet;

@Frontlet
class SimpleFrontlet {

    @ModelData("greeting")
    String getGreeting() {
        return "Huhu !";
    }
}
