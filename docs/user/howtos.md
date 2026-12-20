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

In an existing Java app, create `ProductsPage.java` in the application package. Import `dev.meak.Page`.

```java
@Page("/products.html")
public class ProductsPage {}
```

Create `ProductsPage.html` beside it with `<html xmlns:m="https://meak.dev/xsd"><body><h1>Products</h1></body></html>`. Link from the home template with `<a m:page="/products.html">Products</a>`. The URL and the template filename serve different purposes.

**Check** · Follow the link and reload the URL directly. Both should show Products. [Details and example](template-location-and-mapping.md#default-location)

## Link to a record by ID

Map the controller with `@Page("/products/{id}.html")`. Inside a repeated product row use `<a m:page="/products/${product.id}.html">View</a>`. Receive `@PathVariable("id") long id` on the model method. Check access before returning the record.

**Check** · Bookmark two different rows and reopen each URL. [Details and example](navigation.md#page-urls-and-path-variables)

## Reuse a header

Register a class with `@Include("header")` and place the header fragment in its matching template. Insert `<header m:include="header"></header>` on each page. The name is a registered key. Use a frontlet if the header needs actions of its own.

**Check** · Change one heading in the shared template and open both pages. [Details and example](tags-and-attributes.md#includes)

## Update part of a page

Give a cart its own `@Frontlet` class named `CartFrontlet` and a matching HTML fragment. Insert `<m:frontlet name="CartFrontlet"/>` on the page. Put cart model methods and the cart button action on the frontlet. A void action refreshes its current view. To swap components use a frontlet container instead.

**Check** · Click the cart button. Verify the count changes and the surrounding page stays in place. [Details and example](tags-and-attributes.md#frontlets)

## Render a list

Return a collection from a controller method annotated with `@ModelData("items")`. Repeat the row itself so each test can address a stable record ID.

```html
<ul>
    <li m:repeat="item:items" id="row-${item.id}">${item.name}</li>
</ul>
```

**Check** · Render zero and two records. Look up both distinct row IDs. [Details and example](tags-and-attributes.md#iteration)

## Submit a form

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

**Check** · Submit a changed address and verify the service receives the new value once. [Details and example](forms-and-validation.md#basic-form-binding)

## Add two submit buttons

Inside one `<form m:binding="document">`, add `<button type="submit" m:action="saveDraft">Draft</button>` and `<button type="submit" m:action="publish">Publish</button>`. Define two actions with the corresponding names. Both receive `@FormData("document") Document document`. Add a nested `m:parameter` only for extra arguments.

**Check** · Exercise both buttons independently. Saving a draft must leave publication untouched. [Details and example](forms-and-validation.md#multiple-submit-actions)

## Validate an email address

On the input model use `@Mandatory @EMail String email` from `dev.meak.validation`. Bind the input with `m:binding="email"` and place `<m:message message-for="email"/>` next to it in the form. Keep the write in the submit action so failed validation prevents it.

**Check** · Try blank and malformed input. Correct the existing form and verify a single successful write. [Details and example](forms-and-validation.md#validation)

## Add a custom validator

Define a runtime annotation for the input field with `@Validate(validatorClass = SkuValidator.class, messageKey = "validation.sku")`. Register `SkuValidator` as a bean implementing `Validator<String>`. In `validate(String value, AnnotatedElement target, UserContext userContext)` throw `new ValidatorException()` on rejection. Add the message key to your translations and apply the annotation to the field.

**Check** · Reject an unknown SKU and accept a known one. Verify the field message disappears. [Details and example](forms-and-validation.md#custom-validators)

## Open a dialog

For a customer list, create `EditCustomerModal.java` with `@Modal` and a matching `EditCustomerModal.html` fragment. Omit `@Frontlet`. Inside the repeated row add the trigger.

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

**Check** · Open the second row and verify the dialog shows its values while the list remains visible. [Details and example](modals.md#define-a-modal)

## Open a dialog from Java

When an action decides whether to open the editor, pass the row ID to the action as `@ActionParameter("id") Long id`. Return `ModalResponse.open(EditCustomerModal.class).parameter("id", id)`. Read the value on the receiving side with `@ModalParameter("id")`. For an unconditional trigger use `m:modal`.

**Check** · Cover both the branch that opens the editor and the branch that stays on the page. [Details and example](modals.md#open-or-close-from-java)

## Refresh the list after saving a dialog

In the modal, save against the selected ID after checking access. Refresh the immediate opener on success.

```java
@Action("save")
public ModalResponse save(@ModalParameter("id") Long id, @FormData("customer") Customer form) {
    service.save(id, form);
    return ModalResponse.close().reloadParent();
}
```

For Cancel use a separate `type="button"` action returning `ModalResponse.close()`.

**Check** · Verify a rejected save leaves the editor open, a valid save changes the visible row and Cancel discards edits. [Details and example](modals.md#open-or-close-from-java)

## Confirm a deletion

Inside each list row, expose the destructive action only on the second button. There is no `m:confirm` attribute.

```html
<details>
    <summary>Delete</summary>
    <button id="delete-${item.id}" m:action="delete">
        <m:parameter name="id" value="${item.id}"/>Confirm deletion
    </button>
</details>
```

Read `@ActionParameter("id")` in the action and enforce authorization before deleting.

**Check** · Open and close the disclosure without deleting. Then confirm and verify only the selected row disappears. [Details and example](troubleshooting.md#unknown-meak-attribute-name-on-tag)

## Refresh other browsers

Keep a shared order list up to date without polling or client code. MEAK sends a refresh event over Server-Sent Events (SSE). The browser reloads the model from the server.

1. Put `@RefreshOnUpdateEvents("orders-changed")` on the page controller. To refresh just the list, put it on the list frontlet instead.
2. Inject `RefreshEventPublisher` into the service. After the change commits, call `publisher.publishToAll("orders-changed")` for a shared list.
3. For a private list, use `publisher.publishToUser("orders-changed", userId)` to reach that user's connected devices. Check access again when loading the data.

**Check** · Assign an order in one browser. Verify that a second browser shows the change without a manual reload. For a private list, verify that a different user sees no private data. Reconnect and verify the next change too. [Choosing the right target](events.md#choosing-the-right-target)

## Restrict an action to a role

With authentication configured, put `@Roles("ADMIN")` on the `@Action` method. Hiding a button only changes the UI. Before saving, check the selected record belongs to an allowed account.

**Check** · Verify a denied request cannot change data and an authorized request can. [Details and example](security.md#page-and-action-roles)

## Generate a CRUD package

In a Gradle application with a main class and configured SQL or MongoDB persistence, preview `./gradlew meakDomain --name=Customer --preview`. Inspect paths for collisions. Run `./gradlew meakDomain --name=Customer` to write the files. The Initializr package API also supports explicit fields and mapper options.

**Check** · Run the page test and open the generated URL. Verify create and edit separately. [Details and example](gradle-plugin.md#meakdomain)

## Add a custom SQL query

In the SQL repository, use the mapped type and its primary key type. The example assumes a customers table with a last_name column.

```java
@Repository
interface CustomerRepository extends CrudRepository<Customer, Long> {
    @Select("select * from customers where last_name = {lastName}")
    List<Customer> findByLastName(@Param("lastName") String lastName);
}
```

Match the placeholder and parameter names. Use inherited `save` and `findById` directly. If your mapped type is `CustomerEntity`, use it in both generic positions for customer rows.

**Check** · Query a test database with two matching and one unrelated row. Also check a name with no matches. [Details and example](sql.md#repositories)

## Add a custom MongoDB query

In a `@MongoRepository` interface extending `MongoCrudRepository<Customer, String>`, bind the first method argument using position zero.

```java
@MongoQuery("{ lastName: ?0 }")
List<Customer> findByLastName(String lastName);
```

Use the stored document field name. The method name alone does not define the query.

**Check** · Use an isolated MongoDB test database with matching and nonmatching documents. [Details and example](mongodb.md#repositories)

## Add a database column

Keep the applied creation step. In the existing SQL change set add a new unique step after it.

```java
@Change("002-add-status")
public void addStatus(DDL ddl) {
    ddl.alterTable("customers").addColumn("status").varchar(20);
}
```

Update the mapped class. For populated tables plan a backfill before imposing a required value.

**Check** · Test on an existing schema with rows and on an empty database. Restart and check the migration runs once. [Details and example](sql.md#ddl-builder-and-change-sets)

## Generate a page test

Run `./gradlew meakTests` for Java or Groovy pages. Extend the generated test with the user interaction and expected result. In Kotlin write the page test directly or use a generated CRUD package test. Open the mapped URL with `context.openPage("/customers.html")` to exercise routing.

**Check** · Run the new assertion before implementing the behavior. Confirm the expected failure, implement it and run `./gradlew meakValidate test`. [Details and example](gradle-plugin.md#meaktests)

## Replace a service with a mock

Add Mockito to the test dependencies. Include the page and its frontlets in `@MeakTest`. Declare `@Mock CustomerService service;` with `dev.meak.test.Mock`. Stub `when(service.all()).thenReturn(List.of())` before opening the page. A mock supplies a missing dependency or replaces one matching bean.

**Check** · Verify the empty state and `verify(service).all()`. Use a separate persistence test for the real repository. [Details and example](examples-and-tests.md#mock-a-service-with-mockito)

## Test a dialog

Include the modal controller in the test context. Open the page by URL, arrange a row with a note, then interact through the document.

```java
doc.getElementById("show-note-1").click();
assertEquals("Rings visible", doc.getElementById("note-text").getInnerText());
doc.getElementById("modal-close").click();
assertNull(doc.getElementById("note-text"));
```

Use the IDs from your actual templates.

**Check** · Assert the original list row remains available after closing. Test a rejected submit on the still-open form. [Details and example](modals.md#test-a-rejected-save-and-the-note-dialog)

## Change the application port

From the application module choose one command for the active runtime.

- MEAK Boot — `./gradlew meakRun --port=9090`
- MEAK Boot Native — `./gradlew meakNativeRun --port=9090`
- Spring Boot — `./gradlew bootRun --args='--server.port=9090'`

Stop the old server if it would keep a local database locked.

**Check** · Open a mapped path on localhost port 9090 and perform one real interaction. [Details and example](gradle-plugin.md#meakrun)

## Build a native executable

Use a Java or Kotlin MEAK Boot Native project with GraalVM and the host build tools. Run `./gradlew meakNativeCompile` to build or `./gradlew meakNativeRun` to launch. Check the driver and any libraries that need runtime reflection.

**Check** · Run `./gradlew meakNativeSmokeTest` and exercise a database-backed page in the native application. [Details and example](cloud-native.md#native-tasks)

## Build an HTTP service

A MEAK SPA already handles browser/server communication. Choose an HTTP service for external clients.

1. In the [Initializr](https://meak.dev/initializr/), select **HTTP service**, **Standalone JVM** and **None** for the database. Download and unpack the project.
2. Run `./gradlew test` and then `./gradlew meakRun`. In another terminal run `curl -i http://localhost:8080/hello`. Expect HTTP 200 and a JSON object with a message.
3. Extend the generated controller with [HTTP endpoint annotations](annotations.md#plain-http-endpoint-annotations). Add a test for each new route.

For a preview via MCP (`meak_project`) or REST (`POST /projects`), send `{"name":"demo","package":"demo.app","language":"java","projectType":"http","runtime":"meak-boot","database":"none"}`. Use `"projectType":"spa"` for a web application.
