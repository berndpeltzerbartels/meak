# How-tos

Choose a task in an existing MEAK project. Adapt the Java snippets to your package and service names. After each change run `./gradlew meakValidate test`.

**Pages and components**

- [Add a page](howtos.md#add-a-page)
- [Link to a record by ID](howtos.md#link-to-a-record-by-id)
- [Reuse a header](howtos.md#reuse-a-header)
- [Update part of a page](howtos.md#update-part-of-a-page)
- [Render a list](howtos.md#render-a-list)

**Forms and validation**

- [Submit a form](howtos.md#submit-a-form)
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

**HTTP services**

- [Build an HTTP service](howtos.md#build-an-http-service)

**Data and persistence**

- [Generate a CRUD package](howtos.md#generate-a-crud-package)
- [Add a custom SQL query](howtos.md#add-a-custom-sql-query)
- [Add a custom MongoDB query](howtos.md#add-a-custom-mongodb-query)
- [Add a database column](howtos.md#add-a-database-column)

**Testing and running**

- [Generate a page test](howtos.md#generate-a-page-test)
- [Replace a service with a mock](howtos.md#replace-a-service-with-a-mock)
- [Test a dialog](howtos.md#test-a-dialog)
- [Change the application port](howtos.md#change-the-application-port)
- [Build a native executable](howtos.md#build-a-native-executable)

## Add a page

Give a screen its own URL when users should bookmark or reload it. For an editor over the current screen, [open a dialog](howtos.md#open-a-dialog).

In an existing Java app, create `ProductsPage.java` in the application package. Import `dev.meak.Page`.

```java
@Page("/products.html")
public class ProductsPage {}
```

Create `ProductsPage.html` beside it with `<html xmlns:m="https://meak.dev/xsd"><body><h1>Products</h1></body></html>`. Link from the home template with `<a m:page="/products.html">Products</a>`.

**Watch for** · Changing the URL does not rename the template. Match its filename to the controller.

**Check** · Follow the link and reload the URL directly. Both should show Products. [Details and example](template-location-and-mapping.md#default-location)

## Link to a record by ID

Use a path variable for a shareable detail URL. For a temporary selection in a dialog, pass a modal parameter.

Map the controller with `@Page("/products/{id}.html")`. Inside a repeated product row use `<a m:page="/products/${product.id}.html">View</a>`. Receive `@PathVariable("id") long id` on the model method. Check access before returning the record.

**Watch for** · A user can edit the URL. Authorize the requested record independently of the link.

**Check** · Bookmark two different rows and reopen each URL. [Details and example](navigation.md#page-urls-and-path-variables)

## Reuse a header

Use an include for shared markup. For a header with its own actions, [use a frontlet](howtos.md#update-part-of-a-page).

Register a class with `@Include("header")` and place the header fragment in its matching template. Insert `<header m:include="header"></header>` on each page.

**Watch for** · Use the registered include key, not the fragment filename.

**Check** · Change one heading in the shared template and open both pages. [Details and example](tags-and-attributes.md#includes)

## Update part of a page

Choose a frontlet for a region with its own data and actions. For markup alone, [use an include](howtos.md#reuse-a-header).

Give a cart its own `@Frontlet` class named `CartFrontlet` and a matching HTML fragment. Insert `<m:frontlet name="CartFrontlet"/>` on the page. Put cart model methods and the cart button action on the frontlet. A void action refreshes its current view. To swap components use a frontlet container instead.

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
@Action("save")
void save(@FormData("customer") Customer customer) {
    service.save(customer);
}
```

Use the property name on the input. The button names the action.

**Watch for** · Keep the form key consistent across the template, the provider and the action.

**Check** · Submit a changed address and verify the service receives the new value once. [Details and example](forms-and-validation.md#basic-form-binding)

## Add two submit buttons

Choose two named actions when the same inputs lead to different operations. Use one action for a single outcome.

Inside one `<form m:binding="document">`, add `<button type="submit" m:action="saveDraft">Draft</button>` and `<button type="submit" m:action="publish">Publish</button>`. Define two actions with the corresponding names. Both receive `@FormData("document") Document document`. Add a nested `m:parameter` only for extra arguments.

**Watch for** · Keep both buttons inside the bound form so each action receives the edited values.

**Check** · Exercise both buttons independently. Saving a draft must leave publication untouched. [Details and example](forms-and-validation.md#multiple-submit-actions)

## Validate an email address

Use the built-in email validator for format checks. Add a custom rule only for further business constraints.

On the input model use `@Mandatory @EMail String email` from `dev.meak.validation`. Bind the input with `m:binding="email"` and place `<m:message message-for="email"/>` next to it in the form. Keep the write in the submit action so failed validation prevents it.

**Watch for** · Format and presence are separate checks. Omit `@Mandatory` for an optional address.

**Check** · Try blank and malformed input. Correct the existing form and verify a single successful write. [Details and example](forms-and-validation.md#validation)

## Add a custom validator

Write a validator for a reusable rule that existing annotations cannot express. For email syntax, [use the built-in validator](howtos.md#validate-an-email-address).

Define a runtime annotation for the input field with `@Validate(validatorClass = SkuValidator.class, messageKey = "validation.sku")`. Register `SkuValidator` as a bean implementing `Validator<String>`. In `validate(String value, AnnotatedElement target, UserContext userContext)` throw `new ValidatorException()` on rejection. Add the message key to your translations and apply the annotation to the field.

**Watch for** · Register the validator with the application context and supply the translation for its message key.

**Check** · Reject an unknown SKU and accept a known one. Verify the field message disappears. [Details and example](forms-and-validation.md#custom-validators)

## Open a dialog

Use a modal to edit a row while keeping the list visible. If a server decision must come first, [open it from Java](howtos.md#open-a-dialog-from-java).

For a customer list, create `EditCustomerModal.java` with `@Modal` and a matching `EditCustomerModal.html` fragment. Inside the repeated row add the trigger.

```html
<button id="dialog-${item.id}" m:modal="EditCustomerModal">
    <m:parameter name="id" value="${item.id}"/>Edit in dialog
</button>
```

In the dialog controller load the selected customer using the same key.

```java
@FormData("customer")
public Customer form(@ModalParameter("id") Long id) {
    return service.form(id);
}
```

Bind the fragment with `<m:form binding="customer">`. For the complete controller, markup and tests see the [customer dialog project](https://meak.dev/public/quickstart/customer-modal.zip).

**Watch for** · A modal already behaves as a frontlet. Annotate its controller only with `@Modal`.

**Check** · Open the second row and verify the dialog shows its values while the list remains visible. [Details and example](modals.md#define-a-modal)

## Open a dialog from Java

Choose this when a server action decides whether to open the editor. For unconditional opening, [use the template trigger](howtos.md#open-a-dialog).

Pass the row ID to the action as `@ActionParameter("id") Long id`. Return `ModalResponse.open(EditCustomerModal.class).parameter("id", id)`. Read the value on the receiving side with `@ModalParameter("id")`.

**Watch for** · Read the incoming action argument and the outgoing modal parameter at their respective boundaries.

**Check** · Cover both the branch that opens the editor and the branch that stays on the page. [Details and example](modals.md#open-or-close-from-java)

## Refresh the list after saving a dialog

Refresh the opener when only the current list needs new data. For other users or tabs, [publish a refresh event](howtos.md#refresh-other-browsers).

In the modal, save against the selected ID after checking access. Refresh the immediate opener on success.

```java
@Action("save")
public ModalResponse save(@ModalParameter("id") Long id, @FormData("customer") Customer form) {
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

**Watch for** · Keep the destructive action on the confirmation button. MEAK has no `m:confirm` attribute.

**Check** · Open and close the disclosure without deleting. Then confirm and verify only the selected row disappears. [Details and example](troubleshooting.md#unknown-meak-attribute-name-on-tag)

## Refresh other browsers

Use push events when another browser or tab must react to a change. For just the dialog opener, [reload its parent](howtos.md#refresh-the-list-after-saving-a-dialog).

Keep a shared order list up to date without polling or client code. MEAK sends a refresh event over Server-Sent Events (SSE). The browser reloads the model from the server.

1. Put `@RefreshOnUpdateEvents("orders-changed")` on the page controller. To refresh just the list, put it on the list frontlet instead.
2. Inject `RefreshEventPublisher` into the service. After the change commits, call `publisher.publishToAll("orders-changed")` for a shared list.
3. For a private list, use `publisher.publishToUser("orders-changed", userId)` to reach that user's connected devices. Check access again when loading the data.

**Watch for** · Publish after commit so a fast subscriber reads the new state. Choose the narrowest audience that needs the update.

**Check** · Assign an order in one browser. Verify that a second browser shows the change without a manual reload. For a private list, verify that a different user sees no private data. Reconnect and verify the next change too. [Choosing the right target](events.md#choosing-the-right-target)

## Restrict an action to a role

Use a role for permissions shared by a group. For ownership rules, also check the record in the service.

With authentication configured, put `@Roles("ADMIN")` on the `@Action` method. Before saving, check the selected record belongs to an allowed account.

**Watch for** · A hidden button does not protect a server action.

**Check** · Verify a denied request cannot change data and an authorized request can. [Details and example](security.md#page-and-action-roles)

## Generate a CRUD package

Generate a package for a new persistent feature in an existing app. For a new application, use the [Initializr](https://meak.dev/initializr/).

In a Gradle application with a main class and configured SQL or MongoDB persistence, preview `./gradlew meakDomain --name=Customer --preview`. Inspect paths for collisions. Run `./gradlew meakDomain --name=Customer` to write the files. The Initializr package API also supports explicit fields and mapper options.

**Watch for** · Preview before writing. Check the target paths against existing application files.

**Check** · Run the page test and open the generated URL. Verify create and edit separately. [Details and example](gradle-plugin.md#meakdomain)

## Add a custom SQL query

Use a custom query for a filter beyond the inherited repository operations. Use `findById` for a primary key lookup.

In the SQL repository, use the mapped type and its primary key type. The example assumes a customers table with a last_name column.

```java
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
@MongoQuery("{ lastName: ?0 }")
List<Customer> findByLastName(String lastName);
```

**Watch for** · Bind the first argument with `?0` and use the stored field name. The method name alone does not define the query.

**Check** · Use an isolated MongoDB test database with matching and nonmatching documents. [Details and example](mongodb.md#repositories)

## Add a database column

Add a migration when a table may already exist. For a new, unapplied schema, define the column in the creation step.

Keep the applied creation step. In the existing SQL change set add a new unique step after it.

```java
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

## Replace a service with a mock

Mock a service to isolate a UI behavior. Keep the real repository for persistence tests.

Add Mockito to the test dependencies. Include the page and its frontlets in `@MeakTest`. Declare `@Mock CustomerService service;` with `dev.meak.test.Mock`. Stub `when(service.all()).thenReturn(List.of())` before opening the page. A mock replaces one matching bean or supplies a missing dependency.

**Watch for** · A mock can supply a missing dependency. Passing this test does not prove that the production bean is registered.

**Check** · Verify the empty state and `verify(service).all()`. Use a separate persistence test for the real repository. [Details and example](examples-and-tests.md#mock-a-service-with-mockito)

## Test a dialog

Test a dialog through its opening page when parameter passing, validation or closing matters. Test a pure business rule in the service.

Include the modal controller in the test context. Open the page by URL, arrange a row with a note, then interact through the document.

```java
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

## Build an HTTP service

Choose an HTTP service for external clients or webhooks. A MEAK SPA already handles browser and server communication.

1. In the [Initializr](https://meak.dev/initializr/), select **HTTP service**, **Standalone JVM** and **None** for the database. Download and unpack the project.
2. Run `./gradlew test` and then `./gradlew meakRun`. In another terminal run `curl -i http://localhost:8080/hello`. Expect HTTP 200 and a JSON object with a message.
3. Extend the generated controller with [HTTP endpoint annotations](annotations.md#plain-http-endpoint-annotations). Add a test for each new route.

For a preview via MCP (`meak_project`) or REST (`POST /projects`), send `{"name":"demo","package":"demo.app","language":"java","projectType":"http","runtime":"meak-boot","database":"none"}`. Use `"projectType":"spa"` for a web application.

**Watch for** · Keep ordinary page actions on the controller. A second API for the same UI adds unnecessary work.

**Check** · Call the endpoint from a separate client and assert the status and JSON fields. [Endpoint annotations](annotations.md#plain-http-endpoint-annotations)
