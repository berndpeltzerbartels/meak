package test.page.core;

import dev.meak.context.IntegrationTestContext;
import dev.meak.test.dom.DragAndDrop;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DragDropPageTest {

    private DragDropService service;
    private IntegrationTestContext testContext;

    @BeforeEach
    void init() {
        service = mock(DragDropService.class);
        testContext = IntegrationTestContext.builder()
                .withSingleton(DragDropPage.class)
                .withSingleton(service)
                .build();
    }

    @Test
    void dropCallsActionWithDragValueAndDropValue() {
        var client = testContext.openPage("/dragDrop.html");

        new DragAndDrop(
                client.getDocument().getElementById("source"),
                client.getDocument().getElementById("target")
        ).doDragAndDrop();

        verify(service).move("a2", "a4");
    }

    @Test
    void explicitParameterIndexesAreOneBasedAndCountOnlyActionArguments() {
        var client = testContext.openPage("/dragDrop.html");

        new DragAndDrop(
                client.getDocument().getElementById("source"),
                client.getDocument().getElementById("target-explicit-index")
        ).doDragAndDrop();

        verify(service).move("a2", "a4");
    }

    @Test
    void dropAcceptsSeveralNamedArguments() {
        var doc = testContext.openPage("/dragDrop.html").getDocument();
        new DragAndDrop(doc.getElementById("source"), doc.getElementById("game")).doDragAndDrop();
        verify(service).play(12L, "a2", "a4");
    }

    @Test
    void argumentNamedDollarZeroDoesNotOverwriteTheFirstPosition() {
        var doc = testContext.openPage("/dragDrop.html").getDocument();
        new DragAndDrop(doc.getElementById("source"), doc.getElementById("mixed")).doDragAndDrop();
        verify(service).move("a2", "a4");
    }
}
