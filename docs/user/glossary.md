# MEAK glossary

Start with the behavior you want. For a working change, pick a [how-to](howtos.md).

## Standalone

Choose `meak-boot` for the standalone JVM runtime with built-in dependency injection, or `meak-boot-native` for GraalVM Native Image. Both accept third-party libraries. Choose `spring-boot` for Spring integration. See [runtime choice](runtime-and-dependencies.md#runtime-choice).

## Page

A navigable screen with a URL. Its [page controller](navigation.md#page-urls-and-path-variables) uses `@Page` and supplies data and actions for an HTML template. Choose a page when users should bookmark the destination.

## Frontlet

A [reusable UI component](core-model.md#when-to-use-a-frontlet) with its own controller, template and actions. Choose `@Frontlet` for a region that can change independently, such as a shopping cart. A frontlet container is the named place where the UI can swap one component for another.

## Include

A [shared template fragment](tags-and-attributes.md#includes) registered with `@Include`. Choose it for repeated markup such as a header that needs no independent controller.

## Modal

A [dialog](modals.md) displayed over the current screen. `@Modal` already uses frontlet rendering. Give it its own controller and omit `@Frontlet`. Use a modal for a short interaction that should return to the opener.

## Model data

Values supplied for display by a [controller](core-model.md). A method annotated with `@ModelData("customers")` can supply the collection for a repeated row. Use form data for editable input.

## Form data and binding

[Form data](forms-and-validation.md#basic-form-binding) is the typed object used to populate or receive a form. `@FormData("customer")` names the object. Binding connects that name to the form and each input to a property such as `email`. A separate input class is optional.

## Action

A server method invoked by a [link, button or form submission](navigation.md#action-links-and-buttons). A button with `m:action="save"` invokes `@Action("save")`. A response can navigate, replace a component or close a dialog.

## Parameters

[Parameters](annotations.md) provide context such as a selected row ID. Use `@PathVariable` for a URL segment, `@ActionParameter` for an action argument, `@FrontletParameter` for a component argument and `@ModalParameter` for a dialog argument. Check access on the server.

## Refresh event

MEAK uses Server-Sent Events (SSE) to push a [named notification](events.md) to open browsers. A subscribed page or frontlet reloads its data from the server. Use it when another browser or part of the application should react. A dialog can refresh its opener directly.

## Repository

A data access interface backed by MEAK. [SQL](sql.md#repositories) and [MongoDB](mongodb.md#repositories) have different repository interfaces. Both provide standard CRUD operations and explicit queries for additional methods.

## Change set

An ordered group of [SQL schema changes](sql.md#ddl-builder-and-change-sets). `@ChangeSet` identifies the group. Each `@Change` identifies one migration step within that group.

## Application context

The [runtime](runtime-and-dependencies.md) creates and connects objects called beans. Constructor injection makes dependencies explicit. MEAK Boot and Spring Boot supply different contexts. A [test context](examples-and-tests.md#build-the-test-context) can load just the classes needed for one scenario.
