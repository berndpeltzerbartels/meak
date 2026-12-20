package dev.meak.server;

import dev.meak.ActionParameter;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.Modal;
import dev.meak.ModalParameter;
import dev.meak.PathVariable;
import dev.meak.deserialize.PostProcessingResults;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ControllerDiagnosticsTest {
    @Modal
    @Frontlet
    static class DoubleAnnotation {}

    @Modal(id = "shared")
    static class Note {}

    @Frontlet(id = "shared")
    static class ListView {}

    @Test
    void explainsWhichAnnotationToRemoveBeforeLoadingTemplates() {
        var dialog = new DoubleAnnotation();
        assertThatThrownBy(() -> ResourceService.controllersById(List.of(dialog), List.of(dialog)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(DoubleAnnotation.class.getName())
                .hasMessageContaining("Remove @Frontlet and keep @Modal");
    }

    @Test
    void namesBothControllersForConflictingIds() {
        assertThatThrownBy(() -> ResourceService.controllersById(List.of(new ListView()), List.of(new Note())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate frontlet ID 'shared'")
                .hasMessageContaining(ListView.class.getName())
                .hasMessageContaining(Note.class.getName());
    }

    void edit(@FrontletParameter("id") Long frontlet, @ModalParameter("id") Long modal,
              @PathVariable("id") Long path, @ActionParameter("id") Long action,
              @ActionParameter(index = 2) Long second) {}

    @Test
    void identifiesTheSourceOfEachMissingValue() throws Exception {
        var method = getClass().getDeclaredMethod("edit", Long.class, Long.class, Long.class, Long.class, Long.class);
        var hints = List.of("frontlet opener", "modal opener", "@PathVariable", "on the action", "action argument 2");
        for (int i = 0; i < hints.size(); i++) {
            var parameter = new ControllerMethodParameter(method, method.getParameters()[i], null, i, -1, null);
            assertThatThrownBy(() -> parameter.prepareParameter(new ClientRequest(), new PostProcessingResults(), new ControllerResult()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("key " + (i == 4 ? "$1" : "id"))
                    .hasMessageContaining("ControllerDiagnosticsTest.edit")
                    .hasMessageContaining(hints.get(i));
        }
    }
}
