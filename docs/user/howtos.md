# How-tos

Choose a task in an existing MEAK project. Adapt the Java snippets to your package and service names. After each change run `./gradlew meakValidate test`.

**Pages and components**

- [Embed a frontlet from another application](howtos.md#embed-a-frontlet-from-another-application)
- [Add a page](howtos.md#add-a-page)
- [Link to a record by ID](howtos.md#link-to-a-record-by-id)
- [Reuse a header](howtos.md#reuse-a-header)
- [Update part of a page](howtos.md#update-part-of-a-page)
- [Render a list](howtos.md#render-a-list)

**Forms and validation**

- [Submit a form](howtos.md#submit-a-form)
- [Save and stay on the same page](howtos.md#save-and-stay-on-the-same-page)
- [Navigate to another page after an action](howtos.md#navigate-to-another-page-after-an-action)
- [Form changes disappear after an action](howtos.md#form-changes-disappear-after-an-action)
- [Add two submit buttons](howtos.md#add-two-submit-buttons)
- [Validate an email address](howtos.md#validate-an-email-address)
- [Add a custom validator](howtos.md#add-a-custom-validator)

**Dialogs, actions and updates**

- [Open a dialog](howtos.md#open-a-dialog)
- [Open a dialog from Java](howtos.md#open-a-dialog-from-java)
- [Refresh the list after saving a dialog](howtos.md#refresh-the-list-after-saving-a-dialog)
- [Confirm a deletion](howtos.md#confirm-a-deletion)
- [Refresh other browsers](howtos.md#refresh-other-browsers)
- [Restrict an action to a role](howtos.md#restrict-an-action-to-a-role)

**Background jobs**

- [Schedule a background job](howtos.md#schedule-a-background-job)

**Authentication**

- [Keep users signed in across restarts](howtos.md#keep-users-signed-in-across-restarts)

**HTTP services**

- [Download a file](howtos.md#download-a-file)

- [Validate a postal code and recipient list](howtos.md#validate-a-postal-code-and-recipient-list)
- [Read HTTP parameters and set a response header](howtos.md#read-http-parameters-and-set-a-response-header)
- [Replace and remove an HTTP resource](howtos.md#replace-and-remove-an-http-resource)
- [Build an HTTP service](howtos.md#build-an-http-service)

**Data and persistence**

- [Extend generated CRUD with ownership and workflow](howtos.md#extend-generated-crud-with-ownership-and-workflow)
- [Generate a CRUD package](howtos.md#generate-a-crud-package)
- [Map existing SQL columns and JSON values](howtos.md#map-existing-sql-columns-and-json-values)
- [Add a custom SQL query](howtos.md#add-a-custom-sql-query)
- [Add a custom MongoDB query](howtos.md#add-a-custom-mongodb-query)
- [Add a foreign key across change sets](howtos.md#add-a-foreign-key-across-change-sets)
- [Add a database column](howtos.md#add-a-database-column)

**Testing and running**

- [Generate a page test](howtos.md#generate-a-page-test)
- [Capture a service argument in a test](howtos.md#capture-a-service-argument-in-a-test)
- [Replace a service with a mock](howtos.md#replace-a-service-with-a-mock)
- [Test a dialog](howtos.md#test-a-dialog)
- [Change the application port](howtos.md#change-the-application-port)
- [Build a native executable](howtos.md#build-a-native-executable)


**Change an existing query**

- [Filter a list by status](howtos.md#filter-a-list-by-status)
- [Test a filter against SQL](howtos.md#test-a-filter-against-sql)
- [Combine search and sorting](howtos.md#combine-search-and-sorting)
- [Page through SQL results](howtos.md#page-through-sql-results)
- [Update a status conditionally](howtos.md#update-a-status-conditionally)
- [Roll back a multi-step save](howtos.md#roll-back-a-multi-step-save)
- [Filter MongoDB by date range](howtos.md#filter-mongodb-by-date-range)

**Accounts and authorization**

- [Create a local user](howtos.md#create-a-local-user)
- [Set the first local password](howtos.md#set-the-first-local-password)
- [Change a local password](howtos.md#change-a-local-password)
- [Separate public registration from approval](howtos.md#separate-public-registration-from-approval)
- [Test a protected page](howtos.md#test-a-protected-page)

**Adapt an existing form**

- [Translate a form label](howtos.md#translate-a-form-label)
- [Validate dependent form fields](howtos.md#validate-dependent-form-fields)
- [Limit the number of submitted items](howtos.md#limit-the-number-of-submitted-items)

**Change existing screens and services**

- [Move an editor into a modal](howtos.md#move-an-editor-into-a-modal)
- [Extract a live list into a frontlet](howtos.md#extract-a-live-list-into-a-frontlet)
- [Notify one signed-in user](howtos.md#notify-one-signed-in-user)
- [Test that a failed save sends no event](howtos.md#test-that-a-failed-save-sends-no-event)
- [Move business rules into a service](howtos.md#move-business-rules-into-a-service)

## Keep users signed in across restarts

**MEAK Boot 0.6.0 or later, JDK 21.** Start with [local authentication](security.md#local-authentication).
The runtime and `meak-authentication` provide the types below. Keep your existing credential store.
SQL passwords can survive a restart while cookies become invalid because the default signing keys are temporary.

Run this once in a private directory outside the project and Docker build context. Keep the files across deployments.

```sh
umask 077
mkdir token-keys
openssl rand -hex 32 > token-keys/password
keytool -genkeypair -alias login-1 -keyalg RSA -keysize 3072 -validity 365 \
  -dname "CN=MEAK token signing" -storetype PKCS12 -keystore token-keys/tokens.p12 \
  -storepass:file token-keys/password -keypass:file token-keys/password
```

Mount the directory read-only in the application container, for example with
`--mount type=bind,src="$PWD/token-keys",dst=/run/secrets/meak,readonly`. Only the application user
should be able to read both files. Never copy them into the image. Put `TokenKeys.java` under the scanned
application package and adjust the package declaration.

```java
package example.security;

import dev.meak.auth.LocalJavaKeyStoreKeyProvider;
import dev.meak.auth.LocalKeyProvider;
import dev.meak.context.Bean;
import dev.meak.context.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class TokenKeys {
    @Bean
    public LocalKeyProvider tokenKeys() throws IOException {
        Path dir = Path.of("/run/secrets/meak");
        String password = Files.readString(dir.resolve("password")).stripTrailing();
        return new LocalJavaKeyStoreKeyProvider(
                dir.resolve("tokens.p12").toString(), password, password);
    }
}
```

**Watch for** · Mount the same key store on each restart. A replacement key invalidates existing tokens.

**Check** · Sign in, restart the application with the same files, and open a protected URL in a new tab in the same browser.
An unexpired session should still work. Existing tokens issued with earlier temporary keys require a fresh login once.
These keys sign application tokens. They are separate from TLS certificates.

## Download a file

MEAK Boot includes the HTTP API for file downloads.
Put this controller in the application package. Use fixed file names and check authorization server-side
before returning any private content.

```java
package example;

import dev.meak.http.ContentType;
import dev.meak.http.Controller;
import dev.meak.http.Get;
import dev.meak.http.HttpResponse;
import java.nio.charset.StandardCharsets;

@Controller
public class DownloadController {
    @Get("/downloads/example.txt")
    public void download(HttpResponse response) {
        response.setStatusCode(200);
        response.setContentType(ContentType.TEXT_PLAIN);
        response.addHeader("Content-Disposition", "attachment; filename=example.txt");
        response.setBody("Example".getBytes(StandardCharsets.UTF_8));
    }
}
```

Use a normal link in the page template.

```html
<a href="/downloads/example.txt" download="example.txt">Download example</a>
```

**Watch for** · A file download needs an HTTP response with an attachment header. A page navigation returns HTML.

**Check** · Open the link. Verify the filename and the content of the downloaded file.

## Add a page

Give a screen its own URL when users should bookmark or reload it. For an editor over the current screen, [open a dialog](howtos.md#open-a-dialog).

In an existing Java app, create `ProductsPage.java` in the application package. Import `dev.meak.Page`.

```java
import dev.meak.Page;

@Page("/products.html")
class ProductsPage {}
```

Create `ProductsPage.html` beside it with `<html xmlns:m="https://meak.dev/xsd"><body><h1>Products</h1></body></html>`. Link from the home template with `<a m:page="/products.html">Products</a>`.

**Watch for** · Changing the URL does not rename the template. Match its filename to the controller.

**Check** · Follow the link and reload the URL directly. Both should show Products. [Details and example](template-location-and-mapping.md#default-location)

## Embed a frontlet from another application

Add `meak-distributed` to both applications. Configure `meak.distributed.hosts` in each with the other process’s browser-visible origin. Reference the remote frontlet ID as the default in a local container. Keep its Java class, template and actions in the remote application.

**Watch for** · Both processes must recognize the signed-in user and verify the same tokens. Since 0.5.1 the local login page takes priority over a remote page with the same ID. See the [two-process setup, shared keys and version notes](advanced/microfrontend-architecture.md#run-a-remote-frontlet-with-shared-login).

**Check** · In the browser, verify the shell handles login and the remote runtime handles frontlet requests. Check the remote event stream if other users should see changes without reloading.

## Link to a record by ID

Prefer a path variable for a record ID on a detail page, such as `/orders/42/details.html`. Use `@QueryParameter` for optional filters such as `/orders.html?status=OPEN`.

Inside a list row where `order` is the current item, link directly to the page. No action is needed.

```html
<a m:page="/orders/${order.id}/details.html">View order</a>
```

In `OrderDetailsPage.java`, match the name in `{id}` with `@PathVariable("id")`. For pages, import `dev.meak.PathVariable`. The annotation in `dev.meak.http` belongs to HTTP controllers.

```java
package example.orders;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;

@Page("/orders/{id}/details.html")
class OrderDetailsPage {
    @ModelData("orderId")
    long orderId(@PathVariable("id") long id) {
        return id;
    }
}
```

Place `OrderDetailsPage.html` beside the controller.

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd">
<head><title>Order details</title></head>
<body><h1 id="order-heading">Order ${orderId}</h1></body>
</html>
```

**Read the page URL inside a frontlet or modal.** Both can read the current page’s path and query parameters directly. For `/orders/42/details.html?tab=history`, the following method returns `42/history`. Put it in either an `@Frontlet` or an `@Modal` controller. No forwarding through the page model or `m:parameter` is needed.

```java
import dev.meak.ModelData;
import dev.meak.NullAllowed;
import dev.meak.PathVariable;
import dev.meak.QueryParameter;

@ModelData("summary")
String summary(@PathVariable("id") long id,
               @QueryParameter("tab") @NullAllowed String tab) {
    return id + "/" + (tab == null ? "overview" : tab);
}
```

Use `@FrontletParameter` or `@ModalParameter` for values supplied to that component, such as a selected line item within the order.

**Watch for** · A user can edit the URL. When loading order data, check access to the requested ID in the service. For a temporary selection in a dialog, use a modal parameter.

**Check** · Follow the link for order 42, then open `/orders/42/details.html` directly. Both should show “Order 42”. Try another ID and verify the heading changes. [Page navigation](navigation.md#page-urls-and-path-variables)

## Reuse a header

Use an include for shared markup. For a header with its own actions, [use a frontlet](howtos.md#update-part-of-a-page).

Register a class with `@Include("header")` and place the header fragment in its matching template. Insert `<header m:include="header"></header>` on each page.

**Java imports** · `dev.meak.Include`

**Watch for** · Use the registered include key, not the fragment filename.

**Check** · Change one heading in the shared template and open both pages. [Details and example](tags-and-attributes.md#includes)

## Update part of a page

Choose a frontlet for a region with its own data and actions. For markup alone, [use an include](howtos.md#reuse-a-header).

Give a cart its own `@Frontlet` class named `CartFrontlet` and a matching HTML fragment. Insert `<m:frontlet name="CartFrontlet"/>` on the page. Put cart model methods and the cart button action on the frontlet. A void action refreshes its current view. To swap components use a frontlet container instead.

**Java imports** · `dev.meak.Frontlet`

**Watch for** · A button handled by the surrounding page can refresh more than the cart. Keep the action on the cart.

**Check** · Click the cart button. Verify the count changes and the surrounding page stays in place. [Details and example](tags-and-attributes.md#frontlets)

## Render a list

Repeat a row when each item has the same layout. Introduce a frontlet only if the region needs its own behavior.

Return a collection from a controller method annotated with `@ModelData("items")`. Repeat the row itself so each test can address a stable record ID.

```html
<ul>
    <li m:repeat="item:items" id="row-${item.id}">${item.name}</li>
</ul>
```

**Java imports** · `dev.meak.ModelData`

**Watch for** · A row index can change after sorting. Use the record ID for actions and test selectors.

**Check** · Render zero and two records. Look up both distinct row IDs. [Details and example](tags-and-attributes.md#iteration)

## Submit a form

Use a bound form to submit edited fields together. For a single row ID, pass an action parameter.

Provide an input object from `@FormData("customer") Customer form()`. In the same controller, bind the submit argument to that key. Here the service is constructor-injected.

```html
<form m:binding="customer">
    <input id="email" type="email" m:binding="email"/>
    <m:message message-for="email"/>
    <button id="save" type="submit" m:action="save">Save</button>
</form>
```

```java
import dev.meak.Action;
import dev.meak.FormData;

@Action("save")
void save(@FormData("customer") Customer customer) {
    service.save(customer);
}
```

Use the property name on the input. The button names the action.

**Watch for** · Keep the form key consistent across the template, the provider and the action.

**Check** · Submit a changed address and verify the service receives the new value once. [Details and example](forms-and-validation.md#basic-form-binding)

## Save and stay on the same page

**Use a void action by default when staying on the same page or frontlet.** Save through the service
your providers read. After success, MEAK normally calls that controller's `@FormData` and `@ModelData`
providers again. No navigation or manual reload is needed.

In the [tested timesheet example](https://meak.dev/ai/examples/timesheet.md), change today's six hours to seven.
The service trims the ticket text. The form shows the cleaned text, the row shows seven hours and the total
changes from eight to nine. The total was never part of the submitted form.

```java
import dev.meak.Action;
import dev.meak.FormData;

@Action("save")
void save(@FormData("entry") Timesheet.Entry entry) {
    sheet.save(entry);
}
```

**Watch for** · A separate frontlet has its own lifecycle. Use [update events](events.md) when other components need to refresh.
Use a [navigation response](howtos.md#navigate-to-another-page-after-an-action) only when changing the destination. For a temporary edit, [return the draft](howtos.md#form-changes-disappear-after-an-action).

**Check** · Verify the form, list and total immediately after Save. Open the page again to verify storage independently.

## Navigate to another page after an action

**The return type of the action decides where the browser goes.** To open the detail page of a record you just
created, return a `PageResponse` with its path variable. A `void` action stays on the current page.

The form submits to the `create` action as in [Submit a form](howtos.md#submit-a-form).

```html
<form m:binding="order">
    <input id="customer" m:binding="customer"/>
    <m:message message-for="customer"/>
    <button id="create" type="submit" m:action="create">Create order</button>
</form>
```

The action saves through the service and names the target page and its `{id}`. `OrderDetailsPage` is the page from
[Link to a record by ID](howtos.md#link-to-a-record-by-id) with `@Page("/orders/{id}/details.html")`.

```java
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.PageResponse;

@Action("create")
PageResponse create(@FormData("order") OrderForm form) {
    long id = orders.create(form);
    return PageResponse.of(OrderDetailsPage.class, "id", id);
}
```

Choose the return value by destination.

| After the action | Return |
| --- | --- |
| Stay and refresh the current page or frontlet | `void` |
| Open a page without parameters | the page class, for example `OrderListPage.class` |
| Open a page with path variables or query parameters | `PageResponse.of(...)`, `.queryParameter(...)` |
| Replace a frontlet | the frontlet class or a `FrontletResponse` |
| Close the dialog and reload its opener | `ModalResponse.close().reloadParent()` |

If the link needs no server work, skip the action and use `m:page`, for example `<a m:page="/orders.html">Orders</a>`.

**Watch for** · Return types are evaluated only after an `m:action` call, not for `m:page` links. Prefer `PageResponse`
over building a URL string: the compiler finds the page class and the parameter name must match `{id}`. When validation
fails or the action throws a `ValidationFailedException`, no navigation happens and the form keeps its values.

**Check** · Create an order. The address changes to `/orders/<id>/details.html` and the heading shows that order.
Browser back returns to the form. Submit an invalid value and verify the form stays with its message.
[All navigation responses](navigation.md#choosing-the-right-tool)

## Form changes disappear after an action

A submitted `@FormData` parameter is a snapshot. Mutating it alone does not save anything.
After a successful `void` action, the usual form provider reads the saved state again.
[Save through the service](howtos.md#save-and-stay-on-the-same-page) if the change should last.

For a button that **only fills in a draft**, return the form explicitly. In the
[timesheet example](https://meak.dev/ai/examples/timesheet.md) the user can keep editing before saving.

```java
import dev.meak.Action;
import dev.meak.FormData;

@Action("standardDay")
@FormData("entry")
Timesheet.Entry standardDay(@FormData("entry") Timesheet.Entry entry) {
    return new Timesheet.Entry(entry.ticket(), 8);
}
```

**Watch for** · The returned form supplies this binding for the next render. Other eligible model methods still run.
Validation of submitted fields happens before the action. If validation fails, the action does not run.

**Check** · The typed ticket stays visible. Hours change to eight, the saved total stays unchanged and reopening restores the saved values.

## Add two submit buttons

Choose two named actions when the same inputs lead to different operations. Use one action for a single outcome.

Inside one `<form m:binding="document">`, add `<button type="submit" m:action="saveDraft">Draft</button>` and `<button type="submit" m:action="publish">Publish</button>`. Define two actions with the corresponding names. Both receive `@FormData("document") Document document`. Add a nested `m:parameter` only for extra arguments.

**Java imports** · `dev.meak.FormData`

**Watch for** · Keep both buttons inside the bound form so each action receives the edited values.

**Check** · Exercise both buttons independently. Saving a draft must leave publication untouched. [Details and example](forms-and-validation.md#multiple-submit-actions)

## Validate an email address

Use the built-in email validator for format checks. Add a custom rule only for further business constraints.

On the input model use `@Mandatory @EMail String email` from `dev.meak.validation`. Bind the input with `m:binding="email"` and place `<m:message message-for="email"/>` next to it in the form. Keep the write in the submit action so failed validation prevents it.

**Java imports** · `dev.meak.validation.EMail`, `dev.meak.validation.Mandatory`

**Watch for** · Format and presence are separate checks. Omit `@Mandatory` for an optional address.

**Check** · Try blank and malformed input. Correct the existing form and verify a single successful write. [Details and example](forms-and-validation.md#validation)

## Add a custom validator

Write a validator for a reusable rule that existing annotations cannot express. For email syntax, [use the built-in validator](howtos.md#validate-an-email-address).

Define a runtime annotation for the input field with `@Validate(validatorClass = SkuValidator.class, messageKey = "validation.sku")`. Register `SkuValidator` as a bean implementing `Validator<String>`. In `validate(String value, AnnotatedElement target, UserContext userContext)` throw `new ValidatorException()` on rejection. Add the message key to your translations and apply the annotation to the field.

**Java imports** · `dev.meak.UserContext`, `dev.meak.validation.Validate`

**Watch for** · Register the validator with the application context and supply the translation for its message key.

**Check** · Reject an unknown SKU and accept a known one. Verify the field message disappears. [Details and example](forms-and-validation.md#custom-validators)

## Open a dialog

Use a modal to edit a row while keeping the list visible. If a server decision must come first, [open it from Java](howtos.md#open-a-dialog-from-java).

**Example** · This editor uses the [customer project](https://meak.dev/ai/examples/customer.md) and its `CustomerService`. In an authenticated application, check access to the selected record on both load and save.

**1. Open the dialog** · Put the button in the list row where `item` is the current customer.

```html
<button id="dialog-${item.id}" m:modal="EditCustomerModal">
    <m:parameter name="id" value="${item.id}"/>Edit in dialog
</button>
```

**2. Load and save the selected record** · Create `EditCustomerModal.java`. The ID comes from the opener. The editable values come from the form.

```java
package example.customer;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Modal;
import dev.meak.ModalParameter;
import dev.meak.ModalResponse;

@Modal
class EditCustomerModal {
    private final CustomerService service;

    EditCustomerModal(CustomerService service) {
        this.service = service;
    }

    @FormData("customer")
    Customer form(@ModalParameter("id") Long id) {
        return service.form(id);
    }

    @Action("save")
    ModalResponse save(@ModalParameter("id") Long id, @FormData("customer") Customer form) {
        service.save(id, form);
        return ModalResponse.close().reloadParent();
    }

    @Action("cancel")
    ModalResponse cancel() {
        return ModalResponse.close();
    }
}
```

**3. Bind the form** · Place `EditCustomerModal.html` beside the controller.

```html
<div xmlns:m="https://meak.dev/xsd">
    <h2>Customer details</h2>
    <m:form binding="customer">
        <label for="name">Name</label>
        <input id="name" type="text" m:binding="name" maxlength="254"/>
        <m:message message-for="name"/>
        <label for="email">Email</label>
        <input id="email" type="email" m:binding="email" maxlength="254"/>
        <m:message message-for="email"/>
        <button id="modal-save" m:action="save">Save</button>
        <button id="modal-cancel" type="button" m:action="cancel">Cancel</button>
    </m:form>
</div>
```

**Troubleshooting** · If you see [No modal parameter found for key {key}](troubleshooting.md#no-modal-parameter-found-for-key-key), use the same key on the button and in `@ModalParameter`. To look up another error, send the message to `meak_search` after removing secrets and personal data.

**Watch for** · A modal already behaves as a frontlet. Annotate its controller only with `@Modal`. See [duplicate controller registration](troubleshooting.md#duplicate-key-name).

**Check** · Open the second row and verify the dialog shows its values. Cancel an edit and check that the list is unchanged. Save a change and check the refreshed row. See the [modal guide](modals.md#define-a-modal) or download the [complete project with tests](https://meak.dev/public/quickstart/customer-modal.zip).

## Open a dialog from Java

Choose this when a server action decides whether to open the editor. For unconditional opening, [use the template trigger](howtos.md#open-a-dialog).

Pass the row ID to the action as `@ActionParameter("id") Long id`. Return `ModalResponse.open(EditCustomerModal.class).parameter("id", id)`. Read the value on the receiving side with `@ModalParameter("id")`.

**Java imports** · `dev.meak.ActionParameter`, `dev.meak.ModalParameter`, `dev.meak.ModalResponse`

**Watch for** · Read the incoming action argument and the outgoing modal parameter at their respective boundaries.

**Check** · Cover both the branch that opens the editor and the branch that stays on the page. [Details and example](modals.md#open-or-close-from-java)

## Refresh the list after saving a dialog

Refresh the opener when only the current list needs new data. For other users or tabs, [publish a refresh event](howtos.md#refresh-other-browsers).

In the modal, save against the selected ID after checking access. Refresh the immediate opener on success.

```java
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModalParameter;
import dev.meak.ModalResponse;

@Action("save")
ModalResponse save(@ModalParameter("id") Long id, @FormData("customer") Customer form) {
    service.save(id, form);
    return ModalResponse.close().reloadParent();
}
```

For Cancel use a separate `type="button"` action returning `ModalResponse.close()`.

**Watch for** · Close after a successful write. On validation failure, leave the editor open for correction.

**Check** · Verify a rejected save leaves the editor open, a valid save changes the visible row and Cancel discards edits. [Details and example](modals.md#open-or-close-from-java)

## Confirm a deletion

Use a disclosure for a simple second click. [Open a dialog](howtos.md#open-a-dialog) if users must review more details.

Inside each list row, expose the destructive action only on the second button.

```html
<details>
    <summary>Delete</summary>
    <button id="delete-${item.id}" m:action="delete">
        <m:parameter name="id" value="${item.id}"/>Confirm deletion
    </button>
</details>
```

Read `@ActionParameter("id")` in the action and enforce authorization before deleting.

**Java imports** · `dev.meak.ActionParameter`

**Watch for** · Keep the destructive action on the confirmation button. MEAK has no `m:confirm` attribute.

**Check** · Open and close the disclosure without deleting. Then confirm and verify only the selected row disappears. [Details and example](troubleshooting.md#unknown-meak-attribute-name-on-tag)

## Refresh other browsers

Use push events when another browser or tab must react to a change. For just the dialog opener, [reload its parent](howtos.md#refresh-the-list-after-saving-a-dialog).

Keep a shared order list up to date without polling or client code. MEAK sends a refresh event over Server-Sent Events (SSE). The browser reloads the model from the server.

1. Put `@RefreshOnUpdateEvents("orders-changed")` on the page controller. To refresh just the list, put it on the list frontlet instead.
2. Inject `RefreshEventPublisher` into the service. After the change commits, call `publisher.publishToAll("orders-changed")` for a shared list.
3. For a private list, use `publisher.publishToUser("orders-changed", userId)` to reach that user's connected devices. Check access again when loading the data.

**Java imports** · `dev.meak.RefreshEventPublisher`, `dev.meak.RefreshOnUpdateEvents`

**Watch for** · Publish after commit so a fast subscriber reads the new state. Choose the narrowest audience that needs the update.

**Check** · Assign an order in one browser. Verify that a second browser shows the change without a manual reload. For a private list, verify that a different user sees no private data. Reconnect and verify the next change too. [Choosing the right target](events.md#choosing-the-right-target)

## Restrict an action to a role

Use a role for permissions shared by a group. For ownership rules, also check the record in the service.

With authentication configured, put `@Roles("ADMIN")` on the `@Action` method.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.Roles;

@Action("approve")
@Roles("ADMIN")
void approve(@ActionParameter("id") Long id) {
    service.approve(id);
}
```

The service must enforce any record-specific permissions before saving.

**Watch for** · A hidden button does not protect a server action.

**Check** · Verify a denied request cannot change data and an authorized request can. [Details and example](security.md#page-and-action-roles)

## Schedule a background job

Use `dev.meak.context.Scheduled` on a parameterless `void` method of a MEAK Boot component.
In **0.4.x**, use `fixedRate` or `fixedDelay` with an explicit `timeUnit`.
The clock and cron examples below require **0.5.0**.

```java
import dev.meak.context.Component;
import dev.meak.context.Scheduled;

@Component
class ReportJobs {
    @Scheduled(at = "*:15")
    void hourlySummary() {
        // Build the summary at 00:15, 01:15, 02:15 and so on.
    }

    @Scheduled(cron = "0 0 9 * * MON-FRI", zone = "Europe/Berlin")
    void weekdayReport() {
        // Send the report at 09:00 Berlin time, Monday through Friday.
    }
}
```

**Watch for** · `*:15` runs once an hour. Use `*:*/15` for every quarter hour.
Cron requires six fields starting with seconds. Prepend `0` to a five-field Unix expression.
Without `zone`, the scheduler uses the JVM time zone.

**Check** · Start the application context to validate the expression. In a test, use
`@Scheduled(cron = "* * * * * *", zone = "UTC")` with a latch to observe repeated invocations.
[Intervals, clock patterns and daylight saving time](scheduled-jobs.md#wall-clock-schedules)

## Generate a CRUD package

Generate a package for a new persistent feature in an existing app. For a new application, use the [Initializr](https://meak.dev/initializr/).

In a Gradle application with a main class and configured SQL or MongoDB persistence, preview `./gradlew meakDomain --name=Customer --preview`. Inspect paths for collisions. Run `./gradlew meakDomain --name=Customer` to write the files. The Initializr package API also supports explicit fields and mapper options.

**Watch for** · Preview before writing. Check the target paths against existing application files.

**Check** · Run the page test and open the generated URL. Verify create and edit separately. [Details and example](gradle-plugin.md#meakdomain)

## Extend generated CRUD with ownership and workflow

Start with the generated list, editor and page test when a user still creates and edits records. For example, an employee edits a trip until it is submitted for approval. Keep the existing binding, validation, mapping and tests that still describe that interaction. Choose a backend package for a model that has no editor of its own.

1. Add owner and status to the entity and schema. Leave them out of the editable form. Take the owner from the authenticated `@UserId` and set the initial status in the service.
2. Filter the list by owner. On every read, edit and delete by ID, load the record and check ownership again. Use the existing mapper to copy editable fields onto that record. With MapStruct, explicitly ignore ID, owner, status and decision fields in the update method.
3. Give submit, approve and reject their own actions. Check the allowed transition in the service. Protect the approval view and actions with `@Roles`. For concurrent decisions make the status check and update atomic.
4. Save and return `void` to refresh the current view. Return a navigation response when switching from editor to list. Publish a refresh event if another open browser needs the new state.

**Watch for** · A hidden button does not prevent a request. Never accept an owner or approval status from the form.

**Check** · Adapt the generated create, edit and delete test. Try another account’s ID, a rejected save followed by a correction and an edit after submission. See the [travel expense example](https://github.com/berndpeltzerbartels/meak-reisekosten) for the mapper, owner checks and page test.

## Map existing SQL columns and JSON values

Use an explicit column name for a legacy schema. Keep a small list of tags in one JSON column when
the application always loads the tags with their owner. Here the table has columns `id`, `display_name`,
`tags` and optionally `notes`.

```java
import dev.meak.sql.Column;
import dev.meak.sql.Entity;
import dev.meak.sql.Ignore;
import dev.meak.sql.JsonColumn;
import dev.meak.sql.NoColumn;
import dev.meak.sql.OptionalColumn;
import java.util.List;

@Entity("products")
class Product {
    Long id;
    @Column("display_name") String name;
    @JsonColumn List<String> tags;
    @OptionalColumn String notes;
    @NoColumn String displayLabel;
    @Ignore boolean selected;
}
```

**Watch for** · Both excluded fields stay out of SQL mapping. Choose one exclusion annotation per property.
Reserve `@OptionalColumn` for schemas that genuinely vary. It does not declare SQL nullability.
See [SQL mapping](sql.md).

**Check** · Save a product with two tags and read it back by ID. Verify the name and both tags.
The generated SQL must omit the two display fields and omit `notes` when that column is absent.

## Add a custom SQL query

Use a custom query for a filter beyond the inherited repository operations. Use `findById` for a primary key lookup.

In the SQL repository, use the mapped type and its primary key type. The example assumes a customers table with a last_name column.

```java
import dev.meak.sql.CrudRepository;
import dev.meak.sql.Param;
import dev.meak.sql.Repository;
import dev.meak.sql.Select;
import java.util.List;

@Repository
interface CustomerRepository extends CrudRepository<Customer, Long> {
    @Select("select * from customers where last_name = {lastName}")
    List<Customer> findByLastName(@Param("lastName") String lastName);
}
```

If your mapped type is `CustomerEntity`, use it in both generic positions for customer rows.

**Watch for** · Match placeholder and parameter names. Inherit `save` instead of redeclaring it.

**Check** · Query a test database with two matching and one unrelated row. Also check a name with no matches. [Details and example](sql.md#repositories)

## Add a custom MongoDB query

Use a MongoDB query for document filters beyond the inherited operations. For relational data, [use SQL](howtos.md#add-a-custom-sql-query).

In a `@MongoRepository` interface extending `MongoCrudRepository<Customer, String>`, bind the first method argument using position zero.

```java
import dev.meak.mongodb.MongoQuery;
import java.util.List;

@MongoQuery("{ lastName: ?0 }")
List<Customer> findByLastName(String lastName);
```

**Java imports** · `dev.meak.mongodb.MongoRepository`

**Watch for** · Bind the first argument with `?0` and use the stored field name. The method name alone does not define the query.

**Check** · Use an isolated MongoDB test database with matching and nonmatching documents. [Details and example](mongodb.md#repositories)

<!-- since:0.6.0 -->
## Add a foreign key across change sets

When a new table references a table created in another package, use the other set's stable ID in
`dependsOn`. For example, assume `@ChangeSet("customers")` already creates `customers.id` as a BIGINT primary key.

```java
import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;

@ChangeSet(value = "invoices", dependsOn = "customers")
class InvoiceSchema {
    @Change("001-create")
    void create(DDL ddl) {
        var invoices = ddl.createTable("invoices");
        invoices.addColumn("id").bigint().generatedIdentity().primaryKey();
        invoices.addColumn("customer_id").bigint().notNull().foreignKey("customers", "id");
    }
}
```

**Watch for** · Use database names in `foreignKey`. Keep the old migration unchanged. For multiple
prerequisites see [foreign keys across change sets](sql.md#foreign-keys-across-change-sets).

**Check** · Verify that a missing customer ID fails, a valid one succeeds and restarting leaves the data intact.

<!-- end-since -->

## Add a database column

Add a migration when a table may already exist. For a new, unapplied schema, define the column in the creation step.

Keep the applied creation step. In the existing SQL change set add a new unique step after it.

```java
import dev.meak.ddl.Change;
import dev.meak.ddl.DDL;

@Change("002-add-status")
public void addStatus(DDL ddl) {
    ddl.alterTable("customers").addColumn("status").varchar(20);
}
```

Update the mapped class. For populated tables plan a backfill before imposing a required value.

**Watch for** · Editing an applied step will not migrate existing installations.

**Check** · Test on an existing schema with rows and on an empty database. Restart and check the migration runs once. [Details and example](sql.md#ddl-builder-and-change-sets)

## Generate a page test

Generate a starting test for a Java or Groovy page. For Kotlin, write the test directly or extend a generated CRUD test.

Run `./gradlew meakTests` for Java or Groovy pages. Extend the generated test with the user interaction and expected result. Open the mapped URL with `context.openPage("/customers.html")` to exercise routing.

**Watch for** · A successful page load alone does not exercise a button. Add an assertion for its observable effect.

**Check** · Run the new assertion before implementing the behavior. Confirm the expected failure, implement it and run `./gradlew meakValidate test`. [Details and example](gradle-plugin.md#meaktests)

## Capture a service argument in a test

Use a spy when the real implementation should run. Add Mockito to the test dependencies.
This small test checks both the saved value and what the caller passed in.

```java
import dev.meak.boot.test.MeakTest;
import dev.meak.test.Captor;
import dev.meak.test.Spy;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@MeakTest
class TicketTest {
    static class Tickets {
        String saved;
        void save(String value) { saved = value.strip(); }
    }

    @Spy Tickets tickets;
    @Captor ArgumentCaptor<String> submitted;

    @Test
    void keepsTheSubmittedTextSeparateFromTheSavedValue() {
        tickets.save("  Review  ");
        verify(tickets).save(submitted.capture());
        assertEquals("  Review  ", submitted.getValue());
        assertEquals("Review", tickets.saved);
    }
}
```

**Watch for** · MEAK constructs the spy using a no-argument constructor. A captor is a test field.
It does not replace a service.

**Check** · Run the test. Removing `strip()` should fail only the saved-value assertion.

## Replace a service with a mock

Mock a service to isolate a UI behavior. Keep the real repository for persistence tests.

Add Mockito to the test dependencies. Include the page and its frontlets in `@MeakTest`. Declare `@Mock CustomerService service;` with `dev.meak.test.Mock`. Stub `when(service.all()).thenReturn(List.of())` before opening the page. A mock replaces one matching bean or supplies a missing dependency.

**Java imports** · `dev.meak.boot.test.MeakTest`

**Watch for** · A mock can supply a missing dependency. Passing this test does not prove that the production bean is registered.

**Check** · Verify the empty state and `verify(service).all()`. Use a separate persistence test for the real repository. [Details and example](examples-and-tests.md#mock-a-service-with-mockito)

## Test a dialog

Test a dialog through its opening page when parameter passing, validation or closing matters. Test a pure business rule in the service.

Include the modal controller in the test context. Open the page by URL, arrange a row with a note, then interact through the document.

```java
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

doc.getElementById("show-note-1").click();
assertEquals("Rings visible", doc.getElementById("note-text").getInnerText());
doc.getElementById("modal-close").click();
assertNull(doc.getElementById("note-text"));
```

Use the IDs from your actual templates.

**Watch for** · After a rejected save, correct the current form without reopening the dialog.

**Check** · Assert the original list row remains available after closing. Test a rejected submit on the still-open form. [Details and example](modals.md#test-a-rejected-save-and-the-note-dialog)

## Change the application port

Select another port for a second local application or a busy default port. Keep the default if it is free.

From the application module choose one command for the active runtime.

- MEAK Boot — `./gradlew meakRun --port=9090`
- MEAK Boot Native — `./gradlew meakNativeRun --port=9090`
- Spring Boot — `./gradlew bootRun --args='--server.port=9090'`

**Watch for** · A different port does not release a file database locked by another process.

**Check** · Open a mapped path on localhost port 9090 and perform one real interaction. [Details and example](gradle-plugin.md#meakrun)

## Build a native executable

Use native compilation for a standalone Java or Kotlin deployment that benefits from fast startup. Keep the JVM build for Groovy or Spring Boot in the Initializr.

Use a Java or Kotlin MEAK Boot Native project with GraalVM and the host build tools. Run `./gradlew meakNativeCompile` to build or `./gradlew meakNativeRun` to launch. Check the driver and any libraries that need runtime reflection.

**Watch for** · Check native support for your database driver and any libraries that use reflection.

**Check** · Run `./gradlew meakNativeSmokeTest` and exercise a database-backed page in the native application. [Details and example](cloud-native.md#native-tasks)

## Validate a postal code and recipient list

In a plain HTTP controller validate the bound JSON before calling the service.
The postal code here is a five-digit string so a leading zero survives.

```java
import dev.meak.http.Controller;
import dev.meak.http.Post;
import dev.meak.http.RequestBody;
import dev.meak.validation.AllElementsMandatory;
import dev.meak.validation.EMail;
import dev.meak.validation.Mandatory;
import dev.meak.validation.RegExpr;
import java.util.List;

@Controller
class DeliveryController {
    record Delivery(@Mandatory @RegExpr("[0-9]{5}") String postalCode,
                    @Mandatory @AllElementsMandatory List<@EMail String> recipients) {}

    @Post("/delivery/check")
    public String check(@RequestBody(validate = true) Delivery delivery) {
        return delivery.postalCode();
    }
}
```

**Watch for** · `@AllElementsMandatory` checks entries. An empty list has no entries to check.
See [JSON request validation](annotations.md#validate-a-json-request-body).

**Check** · POST `{"postalCode":"01234","recipients":["a@example.org"]}` as JSON. Expect `01234`.
Replace the address with `null` or change the code to `"123"`. Expect HTTP 400 before the method runs.

## Read HTTP parameters and set a response header

Use `meak-http-controller` for a plain endpoint. This diagnostic reports only whether a bearer
token was supplied. It never echoes its value.

```java
import dev.meak.http.BearerToken;
import dev.meak.http.Controller;
import dev.meak.http.CookieValue;
import dev.meak.http.Get;
import dev.meak.http.ResponseHeader;
import dev.meak.http.UrlParameter;

@Controller
class PreferencesController {
    @Get("/preferences")
    @ResponseHeader(name = "Cache-Control", value = "no-store")
    public String preferences(@UrlParameter("view") String view,
                              @CookieValue("theme") String theme,
                              @BearerToken(optional = true) String token) {
        return "list".equals(view) + "/" + "dark".equals(theme) + "/" + (token != null);
    }
}
```

**Watch for** · Token extraction alone does not authenticate anyone. Use `@QueryParameter` in SPA
controllers and `@UrlParameter` in plain HTTP endpoints.

**Check** · Request `/preferences?view=list` with cookie `theme=dark` and no authorization header.
Expect `true/true/false` and `Cache-Control: no-store`.

## Replace and remove an HTTP resource

Use the HTTP package for both `@PathVariable` and `@Delete`. This small controller delegates writes
to an application service. Register your implementation of `Notes` in the application context.

```java
import dev.meak.http.BodyType;
import dev.meak.http.Controller;
import dev.meak.http.Delete;
import dev.meak.http.PathVariable;
import dev.meak.http.Put;
import dev.meak.http.RequestBody;

@Controller("/notes")
class NotesController {
    interface Notes {
        void replace(long id, String text);
        void remove(long id);
    }

    private final Notes notes;

    NotesController(Notes notes) { this.notes = notes; }

    @Put("/{id}")
    public String replace(@PathVariable("id") long id, @RequestBody(BodyType.TEXT) String text) {
        notes.replace(id, text);
        return "updated";
    }

    @Delete("/{id}")
    public String remove(@PathVariable("id") long id) {
        notes.remove(id);
        return "removed";
    }
}
```

**Watch for** · `dev.meak.sql.Delete` belongs on a repository method. Apply the application's access
checks before exposing write endpoints.

**Check** · PUT a plain text body to `/notes/42`, then DELETE the same URL. Verify both operations
received ID 42 and only the first received text.

## Build an HTTP service

Choose an HTTP service for external clients or webhooks. A MEAK SPA already handles browser and server communication.

1. In the [Initializr](https://meak.dev/initializr/), select **HTTP service**, **Standalone JVM** and **None** for the database. Download and unpack the project.
2. Run `./gradlew test` and then `./gradlew meakRun`. In another terminal run `curl -i http://localhost:8080/hello`. Expect HTTP 200 and a JSON object with a message.
3. Extend the generated controller with [HTTP endpoint annotations](annotations.md#plain-http-endpoint-annotations). Add a test for each new route.

For a preview via MCP (`meak_preview_project`) or REST (`POST /projects/preview`), send `{"name":"demo","package":"demo.app","language":"java","projectType":"http","runtime":"meak-boot","database":"none"}`. Use `"projectType":"spa"` for a web application.

**Watch for** · Keep ordinary page actions on the controller. A second API for the same UI adds unnecessary work.

**Check** · Call the endpoint from a separate client and assert the status and JSON fields. [Endpoint annotations](annotations.md#plain-http-endpoint-annotations)

## Filter a list by status

For a members table with columns `id`, `name` and `status`, keep the existing `@Entity("members")` mapping. Add this method to the existing SQL repository. If the project has a service and mapper, pass the filter through them and map only the selected rows.

```java
import dev.meak.sql.CrudRepository;
import dev.meak.sql.Param;
import dev.meak.sql.Repository;
import dev.meak.sql.Select;
import java.util.List;

@Repository
public interface MemberRepository extends CrudRepository<Member, Long> {
    @Select("SELECT id, name, status FROM members WHERE status = {status} ORDER BY id")
    List<Member> findByStatus(@Param("status") String status);
}
```

For a page with a constructor-injected `MemberRepository repository`, replace its current list provider. Import `ModelData`, `NullAllowed` and `QueryParameter` from `dev.meak`.

```java
import dev.meak.ModelData;
import dev.meak.NullAllowed;
import dev.meak.QueryParameter;
import java.util.List;

@ModelData("members")
List<Member> members(@QueryParameter("status") @NullAllowed String status) {
    return status == null || status.isBlank() ? repository.findAll() : repository.findByStatus(status);
}
```

Keep the existing `m:repeat="member:members"` list. Add links above it.

```html
<a href="/members.html?status=ACTIVE">Active</a>
<a href="/members.html?status=PENDING">Pending</a>
<a href="/members.html?status=INACTIVE">Inactive</a>
<a href="/members.html">All</a>
```

**Java imports** · `dev.meak.sql.Entity`

**Watch for** · `@NullAllowed` matters when the URL has no status. Use `@Select` and `@Param` with the unquoted placeholder `{status}`. A method name alone does not create an SQL query. MEAK SQL uses `@Select`. There is no MEAK `@Query` annotation. Keep existing ownership restrictions in both branches.

**Check** · Seed two active members and one pending member. Open both URLs in separate tests. Assert the exact rows and verify Reset after a filtered view. [Test the filter](howtos.md#test-a-filter-against-sql)

## Test a filter against SQL

Use a dedicated H2 database and the real repository for the [status filter](howtos.md#filter-a-list-by-status). With `@MeakTest(packageClasses = Application.class)` and the application's change sets loaded, add this test. The fixture has active IDs 1 and 4, pending ID 2 and inactive ID 3. Each row has `id="row-${member.id}"`.

```java
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@Test
void filters(IntegrationTestContext context) {
    var doc = context.openPage("/members.html?status=ACTIVE").getDocument();
    assertNotNull(doc.getElementById("row-1"));
    assertNotNull(doc.getElementById("row-4"));
    assertNull(doc.getElementById("row-2"));
    assertNull(doc.getElementById("row-3"));
}
```

**Java imports** · `dev.meak.boot.test.MeakTest`

**Watch for** · A mocked service cannot detect an incorrect SQL placeholder. Use test data in an isolated database. For dialect-specific queries use the production dialect in a test instance.

**Check** · Before implementing the filter, verify the test fails on the unrelated rows. In a second test, open `/members.html` and expect all four. [Test database](sql.md#separate-test-database)

## Combine search and sorting

For a search term in a SQL repository, use the same named binding for values as in the [status filter](howtos.md#filter-a-list-by-status). This example searches a name or email and uses a stable order.

```java
import dev.meak.sql.Param;
import dev.meak.sql.Select;
import java.util.List;

@Select("SELECT id, name, email FROM customers WHERE LOWER(name) LIKE LOWER({byName}) OR LOWER(email) LIKE LOWER({byEmail}) ORDER BY name, id")
List<Customer> search(@Param("byName") String byName, @Param("byEmail") String byEmail);
```

Pass the same pattern to both parameters, for example `"%Ada%"`. Choose from fixed repository methods for different sort orders.

**Watch for** · Bound values cannot stand for column names or SQL keywords. Percent and underscore are LIKE wildcards. Define an escaping policy for literal matching.

**Check** · Test matches in either field, duplicate names, apostrophes, wildcards and no matches. [SQL parameters](sql.md#repositories)

## Page through SQL results

For H2 or PostgreSQL add a repository method with a stable order and a unique tie breaker.

```java
import dev.meak.sql.Param;
import dev.meak.sql.Select;
import java.util.List;

@Select("SELECT id, name, status FROM members ORDER BY name, id LIMIT {size} OFFSET {start}")
List<Member> page(@Param("size") int size, @Param("start") int start);
```

Keep the page number in the URL. Bound the page size on the server and reject negative offsets. Reset the offset when the filter changes.

**Watch for** · Confirm the SQL dialect supports bound limit and offset. Inherited `count()` counts the whole table. A filtered total needs the same predicate as the page query.

**Check** · Seed several equal names across the boundary and verify no duplicate or missing IDs on adjacent pages with unchanged data. [Return types](sql.md#select)

## Update a status conditionally

Use `@Update` for a transition with a prerequisite in the database. Put the authorization check on the server and use the persisted state in the predicate.

```java
import dev.meak.sql.Param;
import dev.meak.sql.Update;

@Update("UPDATE members SET status = 'ACTIVE' WHERE id = {id} AND status = 'PENDING'")
int approve(@Param("id") long id);
```

To deactivate a member, use a separate `@Update` method with `SET status = 'INACTIVE' WHERE id = {id} AND status = 'ACTIVE'`. These operations change a membership record. If deactivation must also block login, enforce the account policy separately.

**Watch for** · Only one affected row means success. Zero can mean an unknown ID or a stale screen. Preserve tenant or ownership predicates where applicable.

**Check** · Approve twice. The second call should affect zero rows. Reject an unauthorized action before calling the repository. [Update counts](sql.md#insert-and-update)

## Roll back a multi-step save

In MEAK Boot put `dev.meak.sql.Transactional` on a service interface method. Inject that interface into the controller. In its implementation, write the member and audit record together.

**Watch for** · Calling a method directly on a manually constructed implementation bypasses the service proxy. Publish UI updates only after the transactional call returns successfully.

**Check** · Make the second insert fail, let the exception propagate and read both tables outside the transaction. Neither write should remain. [Rollback example](advanced/sql-transactions.md#verify-rollback)

## Filter MongoDB by date range

Add a method to an existing `@MongoRepository` with an `Instant` timestamp stored under `start`.

```java
import dev.meak.mongodb.MongoQuery;
import java.time.Instant;
import java.util.List;

@MongoQuery("{ start: { $gte: ?0, $lt: ?1 } }")
List<Visit> inRange(Instant from, Instant until);
```

**Java imports** · `dev.meak.mongodb.MongoRepository`

**Watch for** · Use the stored field name and unquoted positional arguments. Convert calendar days in the user's time zone to a half-open interval.

**Check** · Include a record at the start and exclude one exactly at the next start. Use MongoDB for this test. [Date mapping](mongodb.md#dates-and-times)

## Create a local user

For self-registration, add a public registration page and link it from `src/main/resources/login.html`.
The [complete account, page and template example](security.md#register-a-local-account) shows how to reject
duplicates, assign a fixed role and display feedback without sharing state across visitors.

**Java imports** · `dev.meak.auth.LocalCredentialRepository`, `dev.meak.auth.LocalCredentialService`, `dev.meak.PageResponse`

**Watch for** · `setPassword` can overwrite an existing password. Reserve the username before setting credentials.
Return a fixed message code with `new PageResponse(RegisterPage.class).queryParameter("result", "taken")`.
Keep passwords and personal data out of URLs.

**Check** · Register twice with different passwords. Only the original password should work.
Open a fresh browser session and verify it sees no previous message.

## Set the first local password

For an existing local account, inject `dev.meak.auth.LocalCredentialService` and call `passwords.setPassword("master", initial)` with a secret supplied at deployment. SQL applications can use `meak-authentication` and `meak-local-credentials-sql`. Provide `UserAccountService` for that same user ID and its roles. [Complete first-start component](security.md#provision-the-first-local-admin)

For the complete example with the persistent connection and permission tests, use `meak_documentation` with `{"chapter":"security","section":"provision-the-first-local-admin"}`.

**Java imports** · `dev.meak.auth.LocalCredentialRepository`, `dev.meak.auth.UserAccountService`

**Watch for** · An in-memory database loses credentials when the JVM stops. The setter also replaces an existing password. For one-time provisioning check `LocalCredentialRepository.findByUserId("master")` first and provision on one instance only. Never put passwords in chats, generated projects or logs.

**Check** · Open a protected page, reject a wrong password, then sign in. Remove the initial secret, restart against the same database and sign in again.

## Change a local password

In an authenticated self-service action, take the account ID from `@UserId`. Validate the current password with `LocalCredentialService.validateCredentials(userId, current)`. Reject failure, apply the application's password policy, check confirmation and only then call `setPassword(userId, replacement)`.

**Java imports** · `dev.meak.UserId`, `dev.meak.auth.LocalCredentialService`

**Watch for** · Do not accept the account ID from the form. Password changes and revoking existing sessions are separate operations. Keep secret values out of model data returned to the browser.

**Check** · A wrong current password must leave the account unchanged. Test a new login with both the old and new credentials. [Local login](security.md#local-authentication)

## Separate public registration from approval

Use a public page for registration. Accept only the applicant's editable fields and assign `PENDING` in the service. Put `@Roles("ADMIN")` on the administration page and protect independently callable frontlets and mutation actions too. Use [a conditional update](howtos.md#update-a-status-conditionally) to approve.

**Java imports** · `dev.meak.Roles`

**Watch for** · Keep status, roles and owner ID out of the public form. A membership record is separate from credentials and account roles. A hidden button does not enforce access.

**Check** · Submit a request as a guest. Confirm a guest cannot approve it, a permitted admin can, and a forged public status never takes effect. [Server-side permissions](security.md#page-and-action-roles)

## Test a protected page

For a test of a permitted role, create a `UserAccountImpl`, set the ID and roles, and supply it with `IntegrationTestContext.builder().withSingleton(AccountPage.class).withLoggedInUser(user).build()`. Add the page's dependencies to the same context.

Use `context.openPage("/account.html")` and inspect `client.getWindow().location.href` to verify a redirect to login. Keep tests in `src/test/java`. [Full test for a guest, a regular user and an admin](security.md#provision-the-first-local-admin)

**Java imports** · `dev.meak.auth.UserAccountImpl`, `dev.meak.context.IntegrationTestContext`

**Watch for** · A null password skips account setup. A non-null password calls `saveUserAccount` and sets a password in the test credential service. Verify real credential storage and the login redirect separately.

**Check** · Use independent contexts for a guest, a signed-in user without the role, and an administrator. Verify the denied cases have no side effects. [Authentication in tests](examples-and-tests.md#authentication-in-tests)

## Translate a form label

Add `@LabelKey("member.name")` to the validated field. Define `member.name=Name` in `src/main/resources/messages.properties` and `member.name=Nom` in `messages_fr.properties`. Use the same key in the template.

```html
<label for="name">${messages['member.name']}</label>
<input id="name" m:binding="name" type="text"/>
<m:message message-for="name"/>
```

**Java imports** · `dev.meak.validation.LabelKey`

**Watch for** · A label key does not create a translation. Keep MEAK's built-in validation messages unless their wording must change.

**Check** · Switch the browser locale to French, submit an empty required field and inspect the visible label and global error. [Translation files](forms-and-validation.md#translate-validation-messages)

## Validate dependent form fields

For a rule involving multiple fields, check the bound form in the save action before writing data. For example, when a delivery date precedes the order date, throw `new ValidationFailedException("order.invalidDates")` from `dev.meak.validation`. Add the message key to the application's bundles and place `<m:global-messages/>` inside the form.

**Java imports** · `dev.meak.validation.ValidationFailedException`

**Watch for** · Use field validators for independent constraints. For a rule shared by different callers, enforce the invariant in the service as well.

For a specific field, use `new ValidationFailedException("/order/deliveryDate", "order.invalidDates")`.
Match `<m:form binding="order">` and `<m:message message-for="deliveryDate"/>`. A bare field name does not bind.
Chain `.addGlobalMessage("order.check")` for a summary and define both keys in the message bundle.

**Check** · Submit invalid dates, verify no write, correct the current form and save once. [Action validation](forms-and-validation.md#action-validation-failures)

## Limit the number of submitted items

Apply `@MaxLength(5)` from `dev.meak.validation` to a bound collection or array for at most five entries. Add `@Mandatory` to require at least one entry.

**Java imports** · `dev.meak.validation.Mandatory`, `dev.meak.validation.MaxLength`

**Watch for** · Collection length and individual element validity are separate constraints. The annotation also counts map entries.

**Check** · Test the empty collection, the boundary of five and a rejected sixth item. [Length rules](forms-and-validation.md#limit-the-length-of-a-note)

## Move an editor into a modal

Keep the existing list on the page. Put the edit form in an `@Modal` fragment. Open it with `m:modal` and a nested `<m:parameter name="id" value="${member.id}"/>`. Read the ID with `@ModalParameter("id")` and reload the authorized record on the server. Return `ModalResponse.close().reloadParent()` after saving.

**Java imports** · `dev.meak.Frontlet`, `dev.meak.Modal`, `dev.meak.ModalParameter`, `dev.meak.ModalResponse`

**Watch for** · A modal already has frontlet behavior. Do not add `@Frontlet`. Keep validation errors inside the dialog.

**Check** · Cancel without writing, then edit another row. Reject blank input and correct the still-open form. [Modal example](modals.md#read-a-note-over-a-list)

## Extract a live list into a frontlet

Move the list template and its `@ModelData` provider into a separate `@Frontlet`. Keep page-wide state on the page. Mount the fragment with `<div m:frontlet-container="members" m:default-frontlet="MemberList"></div>` for a frontlet named `MemberList`. Put `@RefreshOnUpdateEvents("members-changed")` on the list.

**Java imports** · `dev.meak.Frontlet`, `dev.meak.ModelData`, `dev.meak.RefreshOnUpdateEvents`

**Watch for** · A static shared layout only needs an include. Use a frontlet when it owns behavior or updates independently. Supply required parameters when opening it.

**Check** · Refresh the list from a second browser and confirm an unrelated form keeps its unsaved text. [Refresh targets](events.md#page-content-or-frontlet)

## Notify one signed-in user

After saving, call `RefreshEventPublisher.publishToUser("inbox-changed", recipientId)` on the injected publisher. On the recipient's list declare `@RefreshOnUpdateEvents("inbox-changed")`.

**Java imports** · `dev.meak.RefreshEventPublisher`, `dev.meak.RefreshOnUpdateEvents`

**Watch for** · Derive the recipient from the authorized operation. The list still needs to enforce access when it reloads.

**Check** · Open two sessions for the recipient and a third for another account. Verify only the recipient's views refresh. [Refresh events](events.md#declare-the-refresh-key)

## Test that a failed save sends no event

In a MEAK test mock `RefreshEventPublisher` with `@Mock`. After a rejected submit, call `verifyNoInteractions(publisher)` from Mockito. Correct the current form, save and call `verify(publisher).publishToAll("members-changed")`.

**Java imports** · `dev.meak.RefreshEventPublisher`, `dev.meak.test.Mock`

**Watch for** · Replace the publisher only. An interaction test cannot establish that the browser's SSE connection is working.

**Check** · Run the integration test and a separate two-browser check. [Publisher test](examples-and-tests.md#verify-a-refresh-event)

## Move business rules into a service

Extract a service interface for the operation. Implement it with a MEAK Boot `@Component` or Spring component and inject the interface through the controller constructor. Let the controller bind form data and select the response. Authorize and persist through the service.

**Java imports** · `dev.meak.context.Component`

**Watch for** · Keep the service independent of HTML element IDs. Pass trusted identity separately from editable values. Preserve the existing repository and mapper when extracting the method.

**Check** · Test the rule against an isolated repository and repeat the original page test. [Mock the service](examples-and-tests.md#mock-a-service-with-mockito)
