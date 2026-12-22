# What can I build with MEAK?

Build a single-page web application in Java, Kotlin or Groovy with annotated server-side controllers and HTML templates. MEAK supplies the browser runtime. You can build interactive screens without writing JavaScript, running npm or maintaining a separate frontend build.

Standalone means MEAK Boot. A normal MEAK Boot `@Component` is shared across visitors.
Keep per-user state separate. A regular void page action reloads the page model in the calling browser.
Use refresh events to update other browsers.

## When to choose MEAK

Consider an order desk. A user filters orders, opens a row in a dialog, corrects a date and saves. The server validates the input, checks access and writes to the database. Only the list needs to refresh. This is a good fit when a JVM team wants to own that whole interaction in one application.

- **Screens and navigation** — link to bookmarkable pages, reuse independent parts of a screen, render lists and conditions, or open [dialogs](modals.md) over the current view.
- **Distributed applications** — one application can serve the page while another supplies an interactive component. See [two MEAK Boot applications with shared login](advanced/microfrontend-architecture.md#run-a-remote-frontlet-with-shared-login).
- **Input** — bind fields to typed objects, format values, upload files, validate input, display errors and handle [multiple submit buttons](forms-and-validation.md#multiple-submit-actions).
- **Internationalization (i18n)** — built-in validation messages are available in English, German, French, Spanish and Polish. [Translate your labels and UI text](forms-and-validation.md#translate-validation-messages) and override only the defaults you want to change.
- **Drag and drop** — move a card or game piece with `m:drag` and `m:drop` inside `m:repeat`. The [drop action](drag-and-drop.md) runs on the server.
- **Live updates without polling** — when a dispatcher assigns an order, other operators can see their lists update without reloading the page. [Push a refresh event](howtos.md#refresh-other-browsers) to all browsers, one client or all connected devices of one signed-in user. MEAK handles the Server-Sent Events (SSE) connection and refreshes the affected page or component. No custom JavaScript is required.
- **Data and access** — use [SQL](sql.md) with migrations, [MongoDB](mongodb.md), or existing services. Protect operations with [authentication and role checks](security.md). Your service decides which records a user may access.
- **Larger applications** — group controllers, templates and tests by business capability. Split independently deployed UI areas with [microfrontends](advanced/microfrontend-architecture.md) when needed. A lightweight runtime does not limit the number of features.

## Serve external clients

A MEAK SPA already handles browser/server communication. You only need [a separate HTTP service](howtos.md#build-an-http-service) when another client, such as a mobile app or a partner system, needs an endpoint. You can also generate plain data classes and services without a database.

## Choose a deployment model

Use [standalone MEAK Boot or Spring Boot](runtime-and-dependencies.md). Standalone includes dependency injection and interface-based aspects. You can register third-party libraries using factory methods. Spring Boot fits an existing Spring environment or a team relying on its starters and dependency management. Both share the same controller and template model with constructor injection.

For cloud deployments where startup time matters, consider [MEAK Boot Native](cloud-native.md) with GraalVM and Java or Kotlin. Check driver and library compatibility first. Groovy runs on the JVM.

## Check the constraints

Actions that need the server require connectivity. For an offline-first editor or a graphics-intensive client, assess how much custom browser code you would have to maintain. JavaScript extensions are possible. A static content site may need no application runtime at all.

Use [Gradle](gradle-plugin.md) for managed versions, project tooling, generated page tests and template validation. A Maven build requires manual setup and lacks those Gradle tasks. Try a [small workflow](howtos.md) before committing to a runtime.
