package test.page.core;

import lombok.RequiredArgsConstructor;
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ClientId;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/dragDrop.html")
@RequiredArgsConstructor
class DragDropPage {

    private final DragDropService service;

    @ModelData("source")
    String source() {
        return "a2";
    }

    @ModelData("target")
    String target() {
        return "a4";
    }

    @Action
    @ModelData("movedBy")
    String move(@ClientId String clientId, @ActionParameter("from") String from, @ActionParameter("to") String to) {
        service.move(from, to);
        return clientId;
    }

    @Action
    void moveExplicitIndex(@ActionParameter(index = 2) String to, @ActionParameter(index = 1) String from) {
        service.move(from, to);
    }

    @Action
    void play(@ActionParameter("from") String from, @ActionParameter("target") String target,
              @ActionParameter("gameId") long gameId) {
        service.play(gameId, from, target);
    }

    @Action
    void mixed(@ActionParameter(index = 1) String first, @ActionParameter("$0") String named) {
        service.move(first, named);
    }
}
