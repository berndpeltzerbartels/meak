# Events

[Documentation map](../../README.md)

Events let server-side application code update already open browser clients after something changes. The main public
event mechanism is a refresh event: a page or frontlet declares an event key, and application code publishes that key
when the UI should reload its model data and render again.

Use refresh events for UI state that can change outside the current browser action, for example a cart counter, a
dashboard tile, a notification badge, or a score display.

The publishing API is `dev.meak.RefreshEventPublisher`. Inject it into a controller or service and call one of its
`publish...` methods. The receiving page or frontlet must declare the same key with `@RefreshOnUpdateEvents`.

This is not an SSO feature. Authentication can be involved when you target a user, but the mechanism itself is a
general UI refresh mechanism.

## Refresh Events

## Declare The Refresh Key

Put `@RefreshOnUpdateEvents` on every page or frontlet that should react to an event key.

```java
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.RefreshOnUpdateEvents;

@Page("/cart.html")
@RefreshOnUpdateEvents("cart-updated")
class CartPage {

    private final CartService cartService;

    CartPage(CartService cartService) {
        this.cartService = cartService;
    }

    @ModelData("itemCount")
    int itemCount() {
        return cartService.currentItemCount();
    }
}
```

```html
<span id="cart-count">${itemCount}</span>
```

When the browser receives `cart-updated`, MEAK reloads the model data for the current page if that page declares the key.
If the page does not declare it, MEAK checks the currently visible frontlets and refreshes those whose controller declares
the key.

Event keys must be declared. Publishing an unknown key is treated as a programming error, because otherwise a typo would
look like a refresh that simply never arrives.

## Navigate after publishing an event

In 0.3.0 a refresh of the current page can overlap an action navigating to a different page.
If the new page displays literal template expressions until reload, check whether the action notified its own
browser before returning a `PageResponse`. When creating a game, for example, notify the opponent with
`publishToUser` and let navigation load the board for the creator. This workaround also skips the creator's
other tabs. Keep notifying both players after ordinary moves.

<!-- since:0.3.1 -->
MEAK now serializes the page switch and model update with pending refreshes. The initiating browser may receive the event too.
<!-- end-since -->

## Refresh after a background task

A shared dashboard shows the progress of a long calculation. The action returns immediately so the user can see
“Calculating…” and cancel. When the result is ready, the worker stores it and sends a refresh event over
Server-Sent Events (SSE). The browser reads the new model automatically, without polling.

Start with a Java 17 MEAK Boot SPA. Add these three files beside the application class under
`src/main/java/example/`. Replace `example` with your application package. No database or extra dependency is needed.

`CalculationPage.java`

```java
package example;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.RefreshOnUpdateEvents;

@Page("/calculation.html")
@RefreshOnUpdateEvents(Calculation.CHANGED)
public class CalculationPage {
    private final Calculation job;

    public CalculationPage(Calculation job) {
        this.job = job;
    }

    @ModelData("status")
    public String status() { return job.status(); }

    @Action
    public void start() { job.start(); }

    @Action
    public void cancel() { job.cancel(); }
}
```

`CalculationPage.html`

```html
<!DOCTYPE html>
<html lang="en" xmlns:m="https://meak.dev/xsd">
<head><title>Shared calculation</title></head>
<body>
    <p id="status">${status}</p>
    <button id="start" m:action="start">Start</button>
    <button id="cancel" m:action="cancel">Cancel</button>
</body>
</html>
```

`Calculation.java`

```java
package example;

import dev.meak.RefreshEventPublisher;
import dev.meak.context.Component;

@Component
public class Calculation {
    public static final String CHANGED = "calculation-changed";
    private final RefreshEventPublisher events;
    private String status = "Ready";
    private Thread worker;

    public Calculation(RefreshEventPublisher events) {
        this.events = events;
    }

    public synchronized String status() { return status; }

    public void start() {
        synchronized (this) {
            if (worker != null) return;
            status = "Calculating…";
            worker = new Thread(this::calculate, "calculation");
            worker.setDaemon(true);
            worker.start();
        }
        events.publishToAll(CHANGED);
    }

    public void cancel() {
        synchronized (this) {
            if (worker == null) return;
            worker.interrupt();
            worker = null;
            status = "Cancelled";
        }
        events.publishToAll(CHANGED);
    }

    private void calculate() {
        String result;
        try {
            Thread.sleep(3000); // Stand-in for a slow operation
            result = "Result: " + (6 * 7);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            return;
        } catch (RuntimeException failed) {
            result = "Calculation failed";
        }
        synchronized (this) {
            if (worker != Thread.currentThread()) return;
            status = result;
            worker = null;
        }
        events.publishToAll(CHANGED);
    }
}
```

**Try it.** Open `/calculation.html` in two browsers. Start in one and leave the other untouched. Both should show
“Calculating…” and then “Result: 42” after three seconds. Start again, cancel and wait past the original deadline.
Both should still show “Cancelled”. A test using `simulatePushEvent` checks the refresh handler. Use real browsers
to check delivery from the worker over SSE.

**Why it works.** The singleton component holds one shared job. Its injected publisher works outside a request.
The slow operation runs outside the lock so model reads and cancellation stay responsive. Checking worker identity
prevents an old result from overwriting a later run. Publish after updating state and releasing the lock.
The initiating browser also refreshes on action return, so keep model reads free of side effects.

**Scope.** This public demo lets every visitor start or cancel the same job. For private jobs, authorize access,
isolate state per owner and capture the target ID during the action. Pass it to the worker for
`publishToClient` or `publishToUser`. For many jobs use a bounded executor and cancel the underlying work as well.

## Page Content Or Frontlet

A value such as a cart counter can live directly in the page template:

```java
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.RefreshOnUpdateEvents;

@Page("/products.html")
@RefreshOnUpdateEvents("cart-updated")
class ProductsPage {

    private final CartService cartService;

    ProductsPage(CartService cartService) {
        this.cartService = cartService;
    }

    @ModelData("cartItemCount")
    int cartItemCount() {
        return cartService.currentItemCount();
    }
}
```

```html
<header>
    <span id="cart-count">${cartItemCount}</span>
</header>
```

That is fine code style when the value belongs to the page and a page refresh is acceptable. Every page that renders the
counter directly must declare the refresh key and expose the model data.

If the same counter should be refreshed as an independent fragment across pages, model it as a frontlet instead:

```java
import dev.meak.Frontlet;
import dev.meak.ModelData;
import dev.meak.RefreshOnUpdateEvents;

@Frontlet
@RefreshOnUpdateEvents("cart-updated")
class CartSummaryFrontlet {

    private final CartService cartService;

    CartSummaryFrontlet(CartService cartService) {
        this.cartService = cartService;
    }

    @ModelData("cartItemCount")
    int cartItemCount() {
        return cartService.currentItemCount();
    }
}
```

```html
<m:frontlet-container container-id="cart-summary" default-frontlet="CartSummaryFrontlet"/>
```

MEAK does not provide a targeted partial reload for arbitrary page markup. A targeted fragment refresh needs a frontlet.
Do not use `PageResponse` from a frontlet action just to force the whole page to reload for a header counter; that makes
the action depend on page navigation when the actual intent is only to refresh a small UI fragment.

## Refresh within the current browser

When a frontlet action changes the cart, MEAK already refreshes that frontlet. To refresh a separate cart counter
in the same browser, put the key on the action. This method belongs to a frontlet with an injected `CartService`.

```java
import dev.meak.Action;

@Action(updateEventKeys = "cart-updated")
void addItem() {
    cartService.addItem();
}
```

The action response carries the key to the browser that submitted it. Use `@RefreshOnUpdateEvents("cart-updated")`
on the counter frontlet. Use `RefreshEventPublisher` for changes outside an action or to reach other clients.

## Publish To All Clients

Inject `RefreshEventPublisher` into a service or controller and publish the declared key.

```java
import dev.meak.Action;
import dev.meak.Page;
import dev.meak.RefreshEventPublisher;

@Page("/cart.html")
class CartPage {

    private final CartService cartService;
    private final RefreshEventPublisher refreshEvents;

    CartPage(CartService cartService, RefreshEventPublisher refreshEvents) {
        this.cartService = cartService;
        this.refreshEvents = refreshEvents;
    }

    @Action
    void addItem() {
        cartService.addItem();
        refreshEvents.publishToAll("cart-updated");
    }
}
```

`publishToAll(...)` sends the event to every connected or recently connected client. If a client is reconnecting its
SSE stream, MEAK keeps the refresh event briefly and delivers it after the reconnect. Use this for public or shared state
such as a scoreboard.

## Test a shared list with two editors

For a [dialog over a list](modals.md#open-from-html), subscribe the list frontlet with `@RefreshOnUpdateEvents("customers-changed")`. After a successful commit publish the same key with `publishToAll`. The sender is included. Returning `ModalResponse.close().reloadParent()` also refreshes the opener locally, so the list may be read twice.

1. Open the list in two independent browser sessions. Open the same record in both and type an unsaved draft in B.
2. In A, clear a required field and save. Check the message, the still-open dialog and the unchanged stored value.
3. Correct the field in A and save again. Wait for the new value in both lists without reloading. A's editor should close.
4. With only the list frontlet subscribed, check that B's editor stays open with its draft intact. Cancel it, reopen the row and verify the newly stored value.

A refresh notification does not prevent concurrent writes. If stale edits must be rejected, compare the submitted revision with the stored revision atomically during the write and handle conflicts in the application. An integration test can simulate a refresh with `context.simulatePushEvent("customers-changed")`. Use real browser sessions to verify SSE delivery.

## Publish To One Client

Use `@ClientId` when only the browser client that triggered an action should refresh.

```java
import dev.meak.Action;
import dev.meak.ClientId;
import dev.meak.Page;
import dev.meak.RefreshEventPublisher;

@Page("/cart.html")
class CartPage {

    private final RefreshEventPublisher refreshEvents;

    CartPage(RefreshEventPublisher refreshEvents) {
        this.refreshEvents = refreshEvents;
    }

    @Action
    void recalculate(@ClientId String clientId) {
        refreshEvents.publishToClient("cart-updated", clientId);
    }
}
```

A client is one browser connection. Two tabs or two devices of the same logged-in user are different clients. If the
client is briefly between SSE connections, MEAK queues the event for the reconnect interval instead of dropping it.

## Publish To One User

Use `publishToUser(...)` when every connected client of the same authenticated user should refresh.

```java
import dev.meak.Action;
import dev.meak.Page;
import dev.meak.RefreshOnUpdateEvents;
import dev.meak.Roles;
import dev.meak.UserId;
import dev.meak.RefreshEventPublisher;

@Page("/account/cart.html")
@Roles("USER")
@RefreshOnUpdateEvents("cart-updated")
class UserCartPage {

    private final CartService cartService;
    private final RefreshEventPublisher refreshEvents;

    UserCartPage(CartService cartService, RefreshEventPublisher refreshEvents) {
        this.cartService = cartService;
        this.refreshEvents = refreshEvents;
    }

    @Action
    void addItem(@UserId String userId) {
        cartService.addItem(userId);
        refreshEvents.publishToUser("cart-updated", userId);
    }
}
```

User targeting requires authentication, because MEAK must know which connected or recently connected clients belong to
which user. It is not the same as client targeting: one user can have several clients. Brief reconnect gaps are handled
the same way as client targeting.

## Publish To Authenticated Users

Use `publishToAllUsers(...)` when every authenticated client should refresh, but anonymous clients should not.

```java
import dev.meak.Action;

@Action
void publishAccountNotice() {
    refreshEvents.publishToAllUsers("account-notice-updated");
}
```

Use this for state that only makes sense after login. Use `publishToAll(...)` when anonymous clients should also receive
the refresh.

## Keep a selection per tab

A shared service keyed by user ID forces every tab of that user to select the same game.
Use `@SessionStorage` for a tab's selection. Each frontlet reads the same key. Check membership again on
the server before returning a game. The following methods belong to the game selector and board respectively.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.SessionStorage;
import dev.meak.UserId;

@Action(value = "open", updateEventKeys = "selection-changed")
@SessionStorage("selectedGame")
Long open(@UserId String user, @ActionParameter("gameId") Long id) {
    return games.find(user, id).orElseThrow().id;
}
```

```java
import dev.meak.ModelData;
import dev.meak.NullAllowed;
import dev.meak.SessionStorage;
import dev.meak.UserId;

@ModelData("board")
BoardView board(@UserId String user, @SessionStorage("selectedGame") @NullAllowed Long id) {
    return id == null ? null : games.board(user, id).orElse(null);
}
```

Subscribe the board to `@RefreshOnUpdateEvents("selection-changed")`. This action update is local to the
current browser view. For real game changes, send a refresh to the affected players. Test switching one
tab while the other stays open. Use the same pattern for a selected customer, ticket or conversation.

## Show a toast after a push

After committing a move, call `events.publishToUser("turn", opponentId)` on the injected
`dev.meak.RefreshEventPublisher`. The event triggers a model load. Produce the toast in that response.
Keep the actual pending turns visible in the list even after the toast disappears.

In a page or frontlet annotated with `@RefreshOnUpdateEvents("turn")`, inject a service that supplies
a monotonically increasing notification number per player. Use the authenticated ID for the lookup.
The example also updates the browser title. The initial load establishes a baseline without an alert.

```java
import dev.meak.ModelData;
import dev.meak.SessionStorage;
import dev.meak.Title;
import dev.meak.ToastMessages;
import dev.meak.UserId;

static class Seen {
    String player;
    long number;
}

@ModelData("pending")
long pending(@UserId String user, @SessionStorage("seenTurn") Seen seen, ToastMessages messages) {
    long number = games.latestTurnNumber(user);
    if (user.equals(seen.player) && number > seen.number) {
        messages.show("Your turn");
    }
    seen.player = user;
    seen.number = number;
    return games.pendingCount(user);
}

@Title
String title(@UserId String user) {
    long count = games.pendingCount(user);
    return count == 0 ? "Chess" : "(" + count + ") Your turn";
}
```

The check suppresses repeated notifications for the same number in one tab. A refresh is a signal to
read current state. It does not guarantee delivery of each individual notification to an offline user.

## Choosing The Right Target

| Need | Use |
| --- | --- |
| Public/shared state changed for every open browser | `publishToAll("key")` |
| Only the current browser client should refresh | `publishToClient("key", clientId)` with `@ClientId` |
| All clients of one logged-in user should refresh | `publishToUser("key", userId)` with `@UserId` |
| All authenticated clients should refresh | `publishToAllUsers("key")` |
