package dev.meak.gson;

import com.google.gson.annotations.SerializedName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TemplateModelSerializationTest {
    static class Square {
        private final String glyph = "P";
        private transient String internal = "hidden";
        public boolean isHasPiece() { return true; }
        public String getPieceClass() { throw new AssertionError("Getter must not run"); }
    }

    record Row(@SerializedName("square") Square cell) {}

    @Test
    void serializesOnlyModelFieldsUnderTheirWireNames() {
        var json = new GsonFactory().gson().toJsonTree(new Row(new Square()));
        assertEquals("{\"square\":{\"glyph\":\"P\"}}", json.toString());
    }
}
