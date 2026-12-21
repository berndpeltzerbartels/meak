# Drag And Drop

[Documentation map](../../README.md)

Use `m:drag` and `m:drop` when a user should drag one value onto a target and the drop should call a normal
server-side `@Action` method.

This is intentionally a small API. It is useful for common cases such as moving a card to another column, assigning an
item to a group, or moving a game piece from one field to another. If you need browser-specific drag previews, multiple
payload values, file drops, or custom pointer behavior, use custom JavaScript.

Drag and drop actions are testable with normal MEAK integration tests. You do not need a real browser just to verify that
a drop calls the expected `@Action` method with the expected values; use `DragAndDrop` from `meak-test` for that.

Inside a repeated board, put `m:drop` on each square and `m:drag` on the child showing the piece. Use `m:if` to
limit which pieces can be dragged. See the [nested repeat example](templates.md#template-shortcuts).
A void page action refreshes the model for the current browser. Check move legality in Java.

## Basic Pattern

The drag element defines one value and gives that value a name:

```html
<span m:drag="from:${field}">Piece</span>
```

The drop element calls an action. The named drag value is available as an action argument:

```html
<div m:drop="move(from, target='${targetField}')">Target</div>
```

The action method receives the evaluated arguments:

```java
import dev.meak.Action;
import dev.meak.ActionParameter;

@Action
void move(@ActionParameter("from") String from, @ActionParameter("target") String target) {
    chessService.move(from, target);
}
```

In this example, `from` is the value from the dragged element and `target` is the value from the drop target.
Name drop arguments with `name=expression` when the value is not already a simple variable. Other injected parameters,
such as `@SharedValue` or `@ClientId`, do not affect action-parameter binding.

## Full Example

```html
<div m:foreach="item:${items}">
    <span m:drag="itemId:${item.id}">
        ${item.label}
    </span>
</div>

<section m:foreach="list:${lists}">
    <h2>${list.name}</h2>
    <div m:drop="move(itemId, listId='${list.id}')">
        Drop here
    </div>
</section>
```

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.Page;

@Page("/board.html")
class BoardPage {

    private final BoardService boardService;

    BoardPage(BoardService boardService) {
        this.boardService = boardService;
    }

    @Action
    void move(@ActionParameter("itemId") String itemId, @ActionParameter("listId") String listId) {
        boardService.move(itemId, listId);
    }
}
```

`m:drag` uses `name:expression` syntax. The name is the temporary variable that is available during the drop action.
The expression is evaluated in the model context of the dragged element.

`m:drop` uses action-call syntax. A simple argument such as `itemId` is also sent as a named action parameter with
that name. Use `name=expression` for constants or values from the drop target's model context.

## Keep The Payload Simple

`m:drag` carries one value. That keeps the feature predictable and keeps the HTML readable.

A drop action can take several named arguments. Drag only the source square. Read the target and game ID
from the drop target's model. Inside a board repeat, `view` is the current game and `sq` is the current square.

```html
<div m:drop="move(from, target='${sq.id}', gameId='${view.gameId}')">
    <span m:if="sq.draggable" m:drag="from:${sq.id}">${sq.glyph}</span>
</div>
```

In the board frontlet, inject the authenticated player separately. Let the service verify participation,
whose turn it is and whether the move is legal. Treat all three browser arguments as untrusted input.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.UserId;

@Action
void move(@UserId String player, @ActionParameter("from") String from,
          @ActionParameter("target") String target, @ActionParameter("gameId") long gameId) {
    games.move(player, gameId, from, target);
}
```

## Testing

Integration tests can execute the same drag and drop flow with `DragAndDrop` from `meak-test`:

```java
import dev.meak.test.dom.DragAndDrop;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Test
void movesItemToTarget() {
    var result = context.openPage("/board.html");
    var document = result.getDocument();

    new DragAndDrop(
            document.getElementById("item-42"),
            document.getElementById("archive")
    ).doDragAndDrop();

    assertEquals("42", boardService.lastMovedItemId());
    assertEquals("archive", boardService.lastTargetId());
}
```

See [Examples and tests](examples-and-tests.md#test-drag-and-drop) for the integration-test API.
