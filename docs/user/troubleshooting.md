# Troubleshooting

[Documentation map](../../README.md)

Find the first relevant exception in the cause chain. Replace project-specific names and remove secrets before searching. Braces below stand for values from your application.

## No frontlet parameter found for key {key}

A controller requests a missing `@FrontletParameter`. Check every opener, including Add and Edit. The name must match the controller parameter exactly. Keep the nested parameter when changing the button label.

In the generated customer example, Add supplies zero to request an empty form. Edit supplies the selected customer's ID. Zero is a convention of this service.

```html
<button id="add" m:frontlet="CustomerFormFrontlet" m:target-container="customer">
    <m:parameter name="id" value="0"/>Add customer
</button>
```

[Frontlet navigation](navigation.md) explains how the opener and target work together. In a [UI test](examples-and-tests.md), click Add and check that the empty form appears. Repeat with Edit and check the loaded values. A button can exist even when clicking it fails.

When an action opens a frontlet in Java, return `FrontletResponse.of(CustomerFormFrontlet.class, "id", 0L)`
for a new record in this example. When a button calls an action with a nested `<m:parameter name="id">`,
read it on that action with `@ActionParameter("id")`. Use `@FrontletParameter("id")` on the receiving frontlet
for values supplied when opening it.

## Unknown MEAK attribute {name} on <{tag}>

Check the [supported attributes](tags-and-attributes.md). For example, `m:confirm` does not ask for confirmation.
On versions that ignore it, the first click can delete the record. Place the action on a separate confirmation
button inside the repeated row. Only the second click invokes the action.

```html
<details>
    <summary>Delete</summary>
    <button id="delete-${item.id}" m:action="delete">
        <m:parameter name="id" value="${item.id}"/>Confirm deletion
    </button>
</details>
```

Test both closing the disclosure without deleting and confirming deletion. For a dialog, use a
[modal](modals.md).

## Duplicate key {name}

This Java exception can come from any map with conflicting keys. Check the stack trace. If it occurs during MEAK controller registration and the key names a controller, look for two registrations under that name. Check for two classes with the same controller name and for a class annotated with both `@Frontlet` and `@Modal`.

For a dialog, remove `@Frontlet` and keep `@Modal`. A modal already uses frontlet rendering internally. To show a note over a list, keep the list and form frontlets and create a separate [modal](modals.md) with its own template. Open it with `m:modal` and read its ID with `@ModalParameter("id")`. Keep all participating controllers in the test context. Run the tests and start the application again to verify registration.

## No modal parameter found for key {key}

Match the nested `m:parameter` on the opener to the `@ModalParameter` name in the dialog. For example, inside a customer row with a variable named `customer`, pass the row ID when opening the editor.

```html
<button m:modal="EditCustomerModal">
    <m:parameter name="id" value="${customer.id}"/>Edit
</button>
```

Check the [complete modal example](modals.md) and open two different rows to verify the selected ID.

## No action parameter found for key {key}

Check the name requested by `@ActionParameter` against the parameters sent by the action. An ID passed when opening a frontlet or modal belongs to that component. Use `@FrontletParameter` or `@ModalParameter` to access it. See [navigation](navigation.md).

## No path variable found for key {key}

Compare the requested path variable with the placeholders in the page route. Check the actual URL used to open the page. See [navigation](navigation.md).

## Duplicate frontlet ID '{id}' on {first} and {second}

Frontlets and modals share one set of IDs. If both classes have the same simple name, set an explicit, distinct ID on one of them and update its openers. If both names in the error are identical, check whether you registered the same controller twice. Run the application to exercise registration.

## No action-method found for action {action} in controller {controller}

Check which controller owns the clicked element. A button inside a frontlet usually calls the frontlet's action. Compare the template action name with the exposed `@Action` name on the controller in the error. A Java method with the right name still needs the annotation. Click the button in a [UI test](examples-and-tests.md).

## @FormData method must not return null for key: {key}

Inspect the return value for both Add and Edit. An empty `Optional` also becomes null. For Add, return a new form object. For Edit, check the selected ID and handle a missing record explicitly. Otherwise a failed lookup could turn an edit into an insert. See [forms and validation](forms-and-validation.md).

## Frontlet not found: {id}

Compare the opener and the container's default frontlet with the registered controller ID. Check explicit IDs after renaming a class. In a focused test, include the target controller as well as the page. See [navigation](navigation.md).

## Page not found: {path}

Check the URL against the page mapping and verify that the application or test context includes the page controller. In a test, open the URL to exercise routing. Opening a controller by class alone cannot verify the URL. See [examples and tests](examples-and-tests.md).

## m:form requires binding.

For `@FormData("customer")`, use `<m:form binding="customer">` or `<form m:binding="customer">`. Inside the form, bind inputs to fields, for example `<input m:binding="name"/>`. Run `./gradlew meakValidate`. See [forms](forms-and-validation.md).

## m:repeat must use var:array syntax.

Use `<li m:repeat="item:items">${item.name}</li>` with `@ModelData("items")`. The left side names one row, the right side supplies the collection. This repeats the element itself. See [templates](templates.md).

## m:foreach must use var:array syntax.

Use `<ul m:foreach="item:items"><li>${item.name}</li></ul>` with `@ModelData("items")`. This repeats the content inside one list. Use `m:repeat` on the row if its own attributes need the row variable. See [templates](templates.md).

## m:default-frontlet requires m:frontlet-container on the same element.

Use both attributes on the same container, for example `<main m:frontlet-container="main" m:default-frontlet="ProductListFrontlet"></main>`. The container name identifies where to render. The default names the controller to load first. See [navigation](navigation.md).

## Template uses "{name}", but no @ModelData with that name exists on {controller}.

Check the root of the expression on the reported line. For `${customer.name}`, the controller needs to expose `customer` as model data. A form binding alone does not make it an expression root. For editable input use [form binding](forms-and-validation.md).

## Template binds "{name}", but no @ModelData or @FormData with that name exists on {controller}.

Compare the binding with the name exposed by the controller owning this template. For an editable form, match `<form m:binding="customer">` to `@FormData("customer")`. Inside the form use the field name. Check [binding examples](forms-and-validation.md).

## Template binds field "{field}" on @FormData "{key}", but that field does not exist on the form object.

Check the Java type returned for this form. A property on the entity alone is insufficient. Correct the field name or add the field to the form and map it in both directions. Run `./gradlew meakValidate test` and check that editing an existing record shows the saved value.

## Cannot inject {field}: expected one bean, found {count}.

For zero matches, check the implementation, the scanned packages and any factory method. For multiple matches, check which implementations satisfy the requested type. In a [focused test](examples-and-tests.md), check the selected classes, packages and mocks. A single field needs exactly one match.

## Singleton of type {type} not found

The active MEAK context contains no instance assignable to this type. Check the context used by the lookup. A focused test can intentionally contain fewer beans than the application. Include the required implementation or provide a test double. See [examples and tests](examples-and-tests.md).

## Duplicate ChangeSet id '{id}' on {first} and {second}

Choose a unique application-wide `@ChangeSet` ID for the new set. Keep the ID of an already executed set stable. Separate packages do not create separate ID namespaces. See [change sets](sql.md#ddl-builder-and-change-sets).

## Duplicate @Change id '{id}' in {type}

Change IDs must be unique within one set. Different sets can each have `001-create`. Give the new method a distinct ID and check its alphabetical execution order. See [change sets](sql.md#ddl-builder-and-change-sets).

## ChangeSet chain must not fork after {type}

Two sets specify the same predecessor. For dependent migrations link them in sequence with `previous`. Independent features may start separate chains without `previous`. Check [migration ordering](sql.md#ddl-builder-and-change-sets) before changing an existing chain.

## Executed DDL changes no longer exist: {changes}

Compare the recorded IDs with the current change sets and check that the correct database and application modules are loaded. Restore missing migrations and original IDs. Apply further schema changes in a new migration. Preserve the execution history. See [change sets](sql.md#ddl-builder-and-change-sets).

## No SQL repository handler for method {method}

Check the method signature. Inherit standard operations such as `save` from `CrudRepository`. For a custom query, use a supported SQL annotation such as `@Select`, or implement a default method using existing operations. A method name alone does not define a query. See [SQL repositories](sql.md).

## No Mongo repository handler for method {method}

Check the inherited methods of `MongoCrudRepository`. For a custom lookup declare a supported query with `@MongoQuery`. Check the parameter positions and exercise the method against the [MongoDB test database](mongodb.md#test-database).

## No Mongo id property on {type}

Use a field or record component named `id`, or mark a differently named property with `@MongoId`. MEAK maps it to MongoDB's `_id`. See [MongoDB mapping](mongodb.md).

## Expected one @MeakBootApplication or @SpringBootApplication in a named package.

Run `meakDomain` in the application module. Ensure exactly one application class there declares a package and a supported startup annotation. Its package determines where generated code goes. Verify with `./gradlew meakDomain --name=Customer --preview`. See [meakDomain](gradle-plugin.md#meakdomain).

## Declare exactly one MEAK persistence dependency: dev.meak:meak-sql or dev.meak:meak-mongodb.

The [domain generator](gradle-plugin.md#meakdomain) needs one persistence choice in the application module. A JDBC driver alone does not select MEAK SQL. The native MongoDB module also counts as MongoDB. If the application uses both backends, write the feature explicitly or generate it in a module with a single backend.

## cannot find -lz

The Linux linker cannot find the zlib development library while building the native executable. On Debian or Ubuntu install `build-essential` and `zlib1g-dev` on the build machine or in the container build stage. Having the runtime library `libz.so.1` alone is insufficient. Run `./gradlew meakNativeCompile` again. See [Linux build prerequisites](cloud-native.md#linux-build-prerequisites).

## Could not create all beans

Read the block below `Failure reasons`. In JUnit this message may appear under `TestInstantiationException` before the test method even runs.

- **Missing Bean** names the consumer first and the missing dependency after `requires bean of type`. If a list frontlet needs `ObservationService`, include its concrete implementation and dependencies in the context. In an isolated UI test, supply a test implementation or a `dev.meak.test.Mock` field of that service type. Registering the interface alone provides no instance. See [Mock a service with Mockito](examples-and-tests.md#mock-a-service-with-mockito) for a complete example. A test opening a modal from a list still needs the services used to render the list.
- **Circular Dependency Found** lists a chain of beans that need each other. Follow the arrows back to the first bean. Move the shared operation to a separate collaborator or remove the dependency that closes the cycle. Scanning more packages will not resolve a cycle.

In a focused test, check the classes and packages selected by `@MeakTest` or the explicit context builder. In the application, check component registration and factory methods. Re-run the failing test or start the application again. See [test context examples](examples-and-tests.md).

## Failed to decode URL parameter '{key}' with value 'null'

A missing string query parameter can fail during binding before the model method runs. For an optional filter use `@QueryParameter("status") @NullAllowed String status`. Handle a missing value and a blank value explicitly. For a required value, fix the link that opens the page. Test the URL both with and without the parameter. [Complete filter](howtos.md#filter-a-list-by-status)

## TestEventConnector failed for update-event key

In MEAK 0.3.0, open the receiving page with `context.openPage(...)` before triggering a service that publishes
refresh events. Check the original exception if a page is already open. Verify the event key and the refreshed
model providers. See [events](events.md) and [authentication in tests](examples-and-tests.md#authentication-in-tests).

<!-- since:0.3.1 -->
The test client ignores pushes while no page is open. It starts receiving them when a page opens.
<!-- end-since -->

## Unexpected token c in JSON at position 1

If the stack mentions `HttpClient.loadPageBodyAttributes`, inspect the templates loaded at startup.
MEAK 0.3.0 can return a non-empty body attribute map as invalid JSON. The first letter in the error
depends on the attribute name. Move `<body class="auth-body">` to `<body><div class="auth-body">`
and close the div before the body ends. A valid template can pass `meakValidate` and still hit this error.

## Field message missing after an action

For `ValidationFailedException` in 0.3.0 check the full path, e.g. `/registration/passwordRepeat`.
Verify the form binding, message key and matching `<m:message>` inside the same form.
[Field and summary example](forms-and-validation.md#show-an-error-next-to-a-field)

## GET /meak/distributed/hosts returns 404

In a standalone 0.3.0 application the browser can probe this optional endpoint at startup and again
after a login redirect. A missing endpoint here means no remote hosts. Investigate other 404s separately.
