package test.frontlet;

import dev.meak.ModelData;
import dev.meak.Frontlet;

@Frontlet
class ScrollTestFrontlet {
    
    @ModelData
    String message() {
        return "Frontlet loaded successfully!";
    }
}
