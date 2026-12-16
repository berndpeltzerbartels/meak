package test.frontlet;

import dev.meak.ModelData;
import dev.meak.Frontlet;

@Frontlet
class ScrollTestFrontlet2 {
    
    @ModelData
    String message() {
        return "Second frontlet loaded!";
    }
}
