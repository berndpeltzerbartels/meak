# Annotation Reference

[Documentation map](../../README.md)

This page is the compact map of the public annotations a MEAK user can meet while building an application. The workflow
chapters explain the details; this page makes sure class, method, field, record-component, and parameter annotations are
findable in one place.

Most applications start with `@Page`, `@ModelData`, `@Action`, `@FormData`, `@PathVariable`, and `@QueryParameter`.
Use [Core model](core-model.md), [Navigation and responses](navigation.md), [Routers](routers.md), [Forms and validation](forms-and-validation.md),
and [Security](security.md) for complete examples.

Java pages, frontlets and modals can use package-private classes, constructors and annotated methods. Use `public` when another package needs access. Java visibility does not protect a route or action. Use `@Roles` or `@Authenticated` to restrict browser access.

## Required annotation arguments

| Annotation | Value | How to check it |
| --- | --- | --- |
| `@Page("/tasks.html")` | Required URL | Open that path in a page test. |
| `@FormData("task")` | Required key | Match it to the form binding and submitted parameter. |
| `@Frontlet` | Optional identifier, defaults to the simple class name | An explicit `id` takes precedence over `value`. |
| `@Modal` | Optional public path, for example `@Modal("/customers/edit")` | Open by controller ID (by default the simple class name) or by the declared path. |
| `@Action` | Optional identifier, defaults to the method name | Click the button and assert the resulting view or state. |

`@Mandatory` checks submitted field values. Template attributes have their [own requirements](tags-and-attributes.md#element-required-attributes). For example, a missing form binding is a template error. An empty required title is a validation error during submission.

## Class Annotations

| Annotation | Use |
| --- | --- |
| `@Page("/path.html")` | Marks a class as a page controller and maps it to a browser URL. |
| `@Router("/path")` | Marks an optional route-only controller. A router has no template and delegates matching URLs to pages from `@Route` methods. See [Routers](routers.md). |
| `@WelcomePage` | Marks the page or single router route that should be used for `/`. |
| `@Frontlet` | Marks a reusable UI controller that renders a replaceable HTML fragment. |
| `@Modal` | Marks a modal dialog controller. See [Modals](modals.md). |
| `@Include("name")` | Registers a reusable HTML fragment that can be inserted with `m:include` or `<m:include>`. |
| `@HtmlFile` | Uses a template file whose name does not follow the default class-name convention. |
| `@DefaultHtmlFile` | Defines a default template file for a package or type. |
| `@Authenticated` | Protects a page, frontlet, action, or action DTO by login without requiring a named role. See [Security](security.md). |
| `@Roles` | Protects a page or frontlet by role. See [Security](security.md). |
| `@ServerOnly` | Keeps a field or record component out of MEAK JSON and rejects client submissions. See [Keep fields on the server](security.md#keep-fields-on-the-server). |
| `@OwnedBy` | Runs an application-defined ownership guard for a submitted DTO. See [Security](security.md#ownership-checks). |
| `@RefreshOnUpdateEvents` | Refreshes a page or frontlet when one of the configured update events is fired. See [Events](events.md). |
| `@MeakBootApplication` | Marks the application entry point for standalone MEAK Boot applications. The main reason is build-time generation: the annotation processor uses this class to generate the `dev.meak.boot.Runner` entry point needed by the Gradle plugin's `meakJar` task. |
| `@MeakHttpApplication` | Marks the application entry point for the advanced HTTP-controller-only runtime. Use it only for applications that deliberately skip the MEAK page/frontend layer; the annotation processor uses this class to generate the `dev.meak.http.Runner` entry point for `meakJar`. |
| `@Component`, `@Service` | Registers ordinary application services in the MEAK context. |
| `@DefaultComponent` | Registers a replaceable default component, mostly useful for libraries and framework extensions. |

## Method Annotations

| Annotation | Use |
| --- | --- |
| `@ModelData` | Exposes a value to the template. The default key is the method/property name. |
| `@FormData` | Loads form data for a named form binding. |
| `@Action` | Marks a method that can be called from an action link, action button, or form submit. May be combined with `@ModelData` or `@FormData` when the action return value should be rendered in the current response. The method still runs only when that action is triggered. |
| `@Route` | Marks a method on a `@Router`. Route methods run before a page controller is selected and must return a navigation value. |
| `@WelcomePage` | Can mark one `@Route` method as the application's welcome route. |
| `@Title` | Supplies a page or frontlet title from Java. |
| `@SharedValue` | Provides a named value for other controller methods during the same request/action processing flow. |
| `@Bean` | Creates a MEAK context bean from a method. |
| `@Init` | Runs initialization code after dependency injection. |
| `@EventListener` | Handles MEAK context events. |
| `@Scheduled` | Runs jobs at intervals, or at clock times with `at`, `cron` and `zone`. See [Scheduled jobs](scheduled-jobs.md). |

### Shared Values

Use `@SharedValue` when one controller processing flow needs the same object in several methods. A typical case is
loading an aggregate once and then using it for display and for an action without duplicating the lookup code.
The provider method must not be annotated with `@Action`: MEAK calls shared-value providers when another method needs
their value, not because a user triggered them directly.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;
import dev.meak.SharedValue;

@Page("/products/{id}.html")
class ProductPage {

    private final ProductService productService;

    ProductPage(ProductService productService) {
        this.productService = productService;
    }

    @SharedValue("product")
    Product product(@PathVariable("id") long id) {
        return productService.findById(id);
    }

    @ModelData("product")
    Product productModel(@SharedValue("product") Product product) {
        return product;
    }

    @Action
    void rename(@SharedValue("product") Product product,
                @ActionParameter("name") String name) {
        product.renameTo(name);
        productService.save(product);
    }
}
```

The shared value is only a controller execution context for the current request or action. It is not session state,
application state, or browser storage.

### Action Results As Model Data

Use `@Action` and `@ModelData` on the same method when a user action should produce a value that is rendered immediately
on the current page or frontlet.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/quote.html")
class QuotePage {
    private final QuoteService quoteService;

    QuotePage(QuoteService quoteService) {
        this.quoteService = quoteService;
    }


    @Action
    @ModelData("calculationResult")
    String calculate(@ActionParameter("productId") long productId) {
        return quoteService.calculate(productId).displayText();
    }
}
```

The method is still an action: it is only called by an action link, action button, or form submit. `@ModelData` only says
where the return value should be placed in the response model.

For normal model methods, `@ModelData(varName = "customer")` is equivalent to `@ModelData("customer")`. The explicit
`varName` form can make examples easier to read when the value names a template variable.

## Parameter, Field, And Record Component Annotations

These annotations can appear on action/model/form parameters, DTO fields, or record components depending on their
purpose.

| Annotation | Use |
| --- | --- |
| `@PathVariable("name")` | Reads a value from a `@Page` path such as `/orders/{id}.html`. |
| `@QueryParameter("name")` | Reads a query parameter from the current page URL, such as `/orders.html?status=open`. Add `@NullAllowed` for an optional string. [Status filter](howtos.md#filter-a-list-by-status) |
| `@ActionParameter("name")` | Reads a one-shot parameter submitted by the action element that triggered the current action. |
| `@FrontletParameter("name")` | Reads a stable parameter of the current frontlet instance, supplied by a frontlet target URL, `<m:parameter>` on a frontlet link/container, or `FrontletResponse`. |
| `@ModalParameter("name")` | Reads a stable parameter of the current modal instance, supplied by a modal target URL, `<m:parameter>` on the opener, or `ModalResponse`. |
| `@FormData("name")` | Initializes form data on methods or injects submitted form data into `@Action` method parameters. Method usage supports `load`. |
| `@Upload` | Binds an uploaded multipart file to a form field or controller parameter. |
| `@SharedValue("name")` | Injects a value produced by another `@SharedValue` method in the same controller processing flow. |
| `@LocalStorage`, `@SessionStorage`, `@ClientState` | Injects browser-side state into an action method parameter. |
| `@ClientId` | Injects the browser client id. |
| `@UserId` | Injects the authenticated user id. |
| `@OwnedBy` | Runs an application-defined ownership guard for a submitted DTO, parameter, field, or record component. See [Security](security.md#ownership-checks). |
| `@UseFormatter` | Selects a formatter for converting form values between strings and Java values. |
| `@Mandatory` | Requires a value. |
| `@AllElementsMandatory` | Requires all elements of an array or collection value. |
| `@EMail` | Requires an email-like value. |
| `@MinLength` | Requires a minimum string length or collection size. |
| `@RegExpr` | Requires a value to match a regular expression. |
| `@LabelKey` | Supplies a context-specific label for validation messages, for example "total price" or "VAT". |
| `@Validate` | Builds a custom validation annotation by connecting it to a validator class. |
| `@NullAllowed` | Allows `null` for values that would otherwise be rejected during deserialization or validation. |
| `@Inject` | Injects a MEAK context bean into a field or constructor. |
| `@Value` | Injects a property value into a field. |

<!-- since:0.3.0 -->
`@MaxLength(n)` limits strings, arrays, collections and maps. Apply it to a field, record component or parameter. See [length validation](forms-and-validation.md#limit-the-length-of-a-note).
<!-- end-since -->
Controller methods may also receive framework objects without an annotation: `UserContext` for the current browser,
authentication, and role state, plus `HttpRequest`, `HttpResponse`, and `RequestContext` for lower-level request access.

### UI Parameters

MEAK keeps action, frontlet, and modal parameters separate because they have different lifetimes.
Use `@ActionParameter` for values submitted by the exact action element the user clicked. Use `@FrontletParameter` for
the stable context of the currently loaded frontlet. Use `@ModalParameter` for the stable context of the currently open
modal. These annotations are for simple values such as strings, numbers, booleans, dates, and enums. Use `@FormData`
for complex objects.

```html
<button m:action="delete">
    <m:parameter name="productId" value="${product.id}"/>
    Delete
</button>

<button m:modal="/customers/edit?customerId=${customer.id}">Edit</button>
```

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.FormData;
import dev.meak.ModalParameter;

@Action
void delete(@ActionParameter("productId") long productId) {
    productService.delete(productId);
}

@FormData("customer")
Customer customer(@ModalParameter("customerId") long customerId) {
    return customerService.form(customerId);
}
```

Frontlet and modal target URLs may contain query strings. Those values are still frontlet or modal parameters and are
therefore read with `@FrontletParameter` or `@ModalParameter`. `@QueryParameter` is only for the query string of the current page URL. Use
`@PathVariable` for values embedded in a page, frontlet, or modal path. Use `@SharedValue`, `@LocalStorage`,
`@SessionStorage`, and `@ClientState` when the value comes from a different source than the current UI parameter set.

Action parameters never implicitly fall back to frontlet or modal parameters. If a method needs both values, name both
parameters explicitly. Positional action parameters are also supported:

```java
import dev.meak.Action;
import dev.meak.ActionParameter;

@Action
void move(@ActionParameter(index = 1) String from, @ActionParameter(index = 2) String to) {
}
```

Use indexes for positional action values, for example function-style template expressions such as drag-and-drop
arguments. The explicit index is 1-based and counts only action values, not Java method parameters. Every
`@ActionParameter` must set either `value` or `index`. An unnamed
`@FrontletParameter Map<String, Integer>` or `@ModalParameter Map<String, T>` receives all current frontlet or modal
parameters when `T` is a simple value type. Map keys must be `String`; values may be strings, numbers, booleans, dates,
or enums. `@ActionParameter` does not support an unnamed map because action parameters are scoped to one triggering
element.

### Configuration Values

Use `@Value` on a field when a component needs a property from `application.properties` or a profile-specific properties
file:

```java
import dev.meak.context.Component;
import dev.meak.context.Init;
import dev.meak.context.Value;

@Component
class MailSettings {

    @Value("mail.host")
    String host;

    @Value(value = "mail.sender", mandatory = false)
    String sender;

    @Init
    void checkHost() {
        if (host.isBlank()) throw new IllegalStateException("mail.host cannot be blank");
    }
}
```

By default, a missing property is an error. Set `mandatory = false` when the value is genuinely optional; the field then
keeps its Java default value when the property is absent. The no-argument `@Init` method checks the value after injection.

### Browser Storage Parameters

`@LocalStorage`, `@SessionStorage`, and `@ClientState` do not send the whole browser state to the server. MEAK scans the
controller methods, collects the storage keys used by annotated parameters, and writes those keys into the client
configuration for the page or frontlet. The browser then sends those configured keys with requests for that page or
frontlet.

Use storage parameters for values that intentionally live in the browser:

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.LocalStorage;

class CartPage {

    @Action("addToCart")
    void addToCart(@LocalStorage("cart") Cart cart,
                   @ActionParameter("productId") String productId) {
        cart.add(productId);
    }
}
```

After the action finishes, MEAK writes the storage parameter value back to the browser. This is most useful for mutable
DTO-like values. Do not use browser storage as the default place for application state; server-side state is usually
simpler and easier to control.

`@ClientState` is intentionally lighter than browser storage. It is useful for short-lived UI state such as selected
items, expanded panels, temporary form context, or other values that would otherwise force extra controller plumbing.
It is not MEAK's default model for variables. Prefer model data, frontlet parameters, modal parameters, action
parameters, and shared values when those describe the flow directly. In particular, do not copy the usual pattern from
pure frontend frameworks and put every variable into client state. MEAK is not a frontend-only framework; controller
model data and server-side flow are first-class parts of the programming model.

Template expressions can read the same storage values, usually inside a storage binding:

```html
<section m:storage-binding="localStorage">
    <span>${defaultValue(localStorage.cart.count, '0')}</span>
</section>
```

## Plain HTTP Endpoint Annotations

**Normal MEAK pages, frontlets, modals, forms, and actions do not need these annotations.** MEAK already handles their
browser/server communication. Use these annotations only when you create plain HTTP endpoints for external non-MEAK
clients, webhooks, scripts, or integration partners.

| Annotation | Use |
| --- | --- |
| `@Controller` | Marks a class as a plain HTTP controller. |
| `@Get`, `@Post`, `@Put`, `@Delete`, `@Head`, `@Options`, `@Trace` | Maps an HTTP method and path. |
| `@RequestBody` | Injects the request body. |
| `@RequestHeader`, `@ResponseHeader`, `@CookieValue`, `@BearerToken` | Reads or writes HTTP metadata. |
| `@UrlParameter`, `@PathVariable` | Reads URL/query data for plain HTTP controllers. |
| `@Upload` | Reads a multipart file from a plain HTTP controller request. |
| `@Produces` | Declares the response content type. |
| `@PublicResources` | Exposes public static resources. |

### Authentication in HTTP controllers

With MEAK Boot or MEAK Spring and MEAK authentication, an HTTP controller reads the current session from
the request's MEAK cookies. Declare a `UserContext` parameter to access that identity. The same instance is
available from `UserContext.getInstance()` during the call. A parameter alone leaves the endpoint public.

```java
import dev.meak.Authenticated;
import dev.meak.Roles;
import dev.meak.UserContext;
import dev.meak.http.Controller;
import dev.meak.http.Get;
import dev.meak.http.Post;
import dev.meak.http.RequestBody;
import dev.meak.http.ResponseEntity;

@Controller
@Authenticated
class AccountApi {
    @Get("/api/me")
    ResponseEntity<String> profile(UserContext user) {
        return ResponseEntity.ok(user.getUserId());
    }

    record Note(String text) {}

    @Post("/api/admin/notes")
    @Roles("ADMIN")
    ResponseEntity<?> addNote(@RequestBody Note note, UserContext user) {
        // Store the note with user.getUserId() as its author.
        return ResponseEntity.noContent();
    }
}
```

MEAK checks controller and method requirements before binding the request body. Both levels must pass.
A protected endpoint returns HTTP 401 for an anonymous request and HTTP 403 for a signed-in user without
the required role. There is no page redirect. On a public endpoint, an anonymous user has no user ID and
an empty role set. A standalone `meak-http-controller` application without a session provider stays anonymous.
`@BearerToken` extracts a header and does not establish a MEAK identity.

Use the current identity only during the call. For asynchronous work, pass the values needed by the task
explicitly. Plain HTTP requests do not rotate MEAK session cookies. Spring MVC controllers outside the
MEAK dispatcher retain their own security configuration.

### Binding HTTP requests

Plain HTTP controllers are still MEAK components, so constructor injection works as usual. They do not render templates
and they do not participate in page/frontlet model loading. The method return value is written as the HTTP response body.

```java
package example.api;

import dev.meak.http.Controller;
import dev.meak.http.ContentType;
import dev.meak.http.Get;
import dev.meak.http.PathVariable;
import dev.meak.http.Post;
import dev.meak.http.Produces;
import dev.meak.http.RequestBody;
import dev.meak.http.RequestHeader;
import dev.meak.http.ResponseEntity;

@Controller
class CustomerApi {
    private final CustomerService customers;

    CustomerApi(CustomerService customers) {
        this.customers = customers;
    }

    @Get("/api/customers/{id}")
    @Produces(ContentType.JSON)
    CustomerDto find(@PathVariable("id") long id,
                     @RequestHeader("Accept-Language") String language) {
        return customers.findDto(id, language);
    }

    @Post("/api/customers")
    @Produces(ContentType.JSON)
    ResponseEntity<CustomerDto> create(@RequestBody Customer form) {
        var customer = customers.create(form);
        return ResponseEntity.created(customer)
                .addHeader("Location", "/api/customers/" + customer.id());
    }
}
```

Use `@UrlParameter("name")` for query parameters, `@PathVariable` for placeholders in the HTTP route, and
`@RequestBody` for JSON-like request bodies. `@CookieValue` and `@BearerToken` are convenience annotations for common
metadata. Use `ResponseEntity` when the endpoint needs a specific status or dynamic response headers. Use
`@ResponseHeader(name = "...", value = "...")` only for fixed headers declared on a method. The action/page
`dev.meak.PathVariable` annotation is a different type and should not be imported for plain HTTP controllers.

## Persistence Annotation Index

SQL and MongoDB annotations live in their own modules. They are listed here so text search finds them from the central
annotation reference; the full behavior belongs in the persistence chapters.

### SQL

| Annotation | Use |
| --- | --- |
| `@Entity` | Maps a class or record to a database table. See [SQL entity mapping](sql.md#entity-mapping). |
| `@Column` | Maps a property to a differently named database column. |
| `@JsonColumn` | Stores a property as JSON in one SQL column. |
| `@NoColumn`, `@Ignore` | Excludes a property from SQL mapping. |
| `@OptionalColumn` | Maps a reusable property only when the column exists. |
| `@Repository` | Marks a SQL repository interface. See [SQL repositories](sql.md#repositories). |
| `@Select` | Executes a query and maps the result. |
| `@Insert`, `@Update`, `@Save`, `@Delete` | Execute or derive write operations. |
| `@Param` | Names a repository method parameter for SQL placeholders. |
| `@Transactional` | Opens a transaction through MEAK interface advice. See [Transactions](sql.md#transactions). |
| `@Function`, `@StoredProcedure` | Calls database functions and stored procedures. |
| `@ChangeSet` | Defines a stable, persisted DDL migration group and marks the class as a MEAK/Spring component. See [DDL builder and change sets](sql.md#ddl-builder-and-change-sets). |
| `@Change` | Marks one DDL migration method inside a change set. See [DDL builder and change sets](sql.md#ddl-builder-and-change-sets). |

### MongoDB

| Annotation | Use |
| --- | --- |
| `@MongoDocument` | Maps a class or record to a MongoDB collection. See [MongoDB documents](mongodb.md#documents). |
| `@MongoId` | Marks a property as the MongoDB `_id` when it is not named `id`. |
| `@MongoField` | Maps a property to a differently named document field. |
| `@MongoIgnore` | Excludes a property from MongoDB mapping. |
| `@MongoRepository` | Marks a MongoDB repository interface. See [MongoDB repositories](mongodb.md#repositories). |
| `@MongoQuery` | Defines an explicit MongoDB JSON query. |
| `@MongoWatch` | Registers a MongoDB change-stream listener. |

## Test Annotation Index

These annotations belong to MEAK integration tests, not application runtime code. See [Examples and tests](examples-and-tests.md)
for complete setup examples.

| Annotation | Use |
| --- | --- |
| `@MeakTest` | Creates a JUnit integration-test context for a MEAK page test. |
| `@Mock` | Supplies a missing dependency or replaces one matching bean with a Mockito mock. |
| `@Spy` | Creates a Mockito-style spy and registers it in the MEAK test context. |
| `@Captor` | Creates a Mockito argument captor for assertions. |

## Advanced And Rarely Needed Annotations

These are public because framework extensions or specialized applications may need them. They are not part of the
normal first application path.

| Annotation | Use |
| --- | --- |
| `@ImportInstances` | Imports component instances into the MEAK runtime. |
| `@Proxy` | Marks an annotation as a context proxy annotation. See [Custom proxies](advanced/custom-proxies.md). |
| `@UseAdvice` | Marks an annotation as an interface advice annotation. See [Aspects and interface advice](advanced/aspects.md). |

### Supply a replaceable service

A library can provide a default for an interface. An application can supply its own component
for that contract. For a host integration, mark the contract with `@ImportInstances` to import
matching host beans into the private MEAK context.

```java
import dev.meak.ImportInstances;

@ImportInstances
interface Greeting {
    String text();
}
```

```java
import dev.meak.context.DefaultComponent;

@DefaultComponent
class DefaultGreeting implements Greeting {
    public String text() { return "Welcome"; }
}
```

### Recognize the built-in login marker

`@Login` marks MEAK's own local login data for validation. This excerpt illustrates the internal
role of the annotation. Do not copy this class into an application. Use `@Authenticated` or
`@Roles` to [protect pages and actions](security.md).

```java
import dev.meak.auth.Login;

@Login
class LoginData {
    private String username;
    private String password;
    private String totpCode;
    private String state;
}
```

### Read a temporary client value

Use the same key on the provider and action parameter. This example starts with the overview
and returns the current client value as model data on demand. Treat client values as user input.

```java
import dev.meak.Action;
import dev.meak.ClientState;
import dev.meak.ModelData;

class PanelActions {
    @ClientState("panel")
    String initialPanel() { return "overview"; }

    @Action("inspect")
    @ModelData("selectedPanel")
    String inspect(@ClientState("panel") String current) { return current; }
}
```

Place the methods on the page or frontlet that handles the action.

### Map less common HTTP methods

These are plain HTTP routes. The optional public resource prefix is limited to files meant for
everyone. The TRACE handler below is a local routing test with a constant response. Omit it on
public servers. It never echoes request headers or cookies.

```java
import dev.meak.http.Controller;
import dev.meak.http.Head;
import dev.meak.http.Options;
import dev.meak.http.PublicResources;
import dev.meak.http.ResponseHeader;
import dev.meak.http.Trace;

@Controller
@PublicResources("/public/icons")
class RouteProbe {
    @Head("/probe")
    public String head() { return ""; }

    @Options("/probe")
    @ResponseHeader(name = "Allow", value = "HEAD, OPTIONS")
    public String options() { return ""; }

    @Trace("/local-probe")
    public String trace() { return "trace"; }
}
```

See also [HTTP parameters and headers](howtos.md#read-http-parameters-and-set-a-response-header)
and [PUT and DELETE](howtos.md#replace-and-remove-an-http-resource).

## Include Syntax

An include always has an annotation and a template:

```java
import dev.meak.Include;

@Include("header")
class Header {
}
```

```html
<m:include name="header"/>
```

The attribute form is equivalent:

```html
<header m:include="header"></header>
```

The string is an include key. It may contain path-like characters if you choose keys such as `layout/header`, but it is
not resolved as a resource path from the template. Only classes annotated with `@Include` are available. This keeps
includes explicit by design: the application decides which fragments may be reused, and templates cannot include
arbitrary files by walking through resource directories.

An include is for markup reuse, not for its own controller state. The included markup is still initialized as part of the
surrounding page or frontlet, so it may use model expressions, MEAK links, action buttons, and parameters that belong to
that surrounding controller.

## Java import reference

Choose `dev.meak.PathVariable` for page navigation and `dev.meak.http.PathVariable` for HTTP controllers. Use `dev.meak.sql.Delete` on SQL repositories and `dev.meak.http.Delete` on HTTP endpoints.

| Package | Types |
| --- | --- |
| `dev.meak` | `Action`, `ActionParameter`, `Authenticated`, `ClientId`, `ClientState`, `DefaultHtmlFile`, `FormData`, `Frontlet`, `FrontletParameter`, `HtmlFile`, `ImportInstances`, `Include`, `LocalStorage`, `Modal`, `ModalParameter`, `ModelData`, `NullAllowed`, `OwnedBy`, `Page`, `PathVariable`, `QueryParameter`, `RefreshOnUpdateEvents`, `Roles`, `Route`, `Router`, `SessionStorage`, `SharedValue`, `Title`, `Upload`, `UseFormatter`, `UserId`, `WelcomePage` |
| `dev.meak.auth` | `Login` |
| `dev.meak.boot` | `MeakBootApplication` |
| `dev.meak.boot.test` | `MeakTest` |
| `dev.meak.context` | `Bean`, `Component`, `DefaultComponent`, `EventListener`, `Init`, `Inject`, `Proxy`, `Scheduled`, `Service`, `UseAdvice`, `Value` |
| `dev.meak.ddl` | `Change`, `ChangeSet` |
| `dev.meak.http` | `BearerToken`, `Controller`, `CookieValue`, `Delete`, `Get`, `Head`, `MeakHttpApplication`, `Options`, `PathVariable`, `Post`, `Produces`, `PublicResources`, `Put`, `RequestBody`, `RequestHeader`, `ResponseHeader`, `Trace`, `UrlParameter` |
| `dev.meak.mongodb` | `MongoDocument`, `MongoField`, `MongoId`, `MongoIgnore`, `MongoQuery`, `MongoRepository`, `MongoWatch` |
| `dev.meak.sql` | `Column`, `Delete`, `Entity`, `Function`, `Ignore`, `Insert`, `JsonColumn`, `NoColumn`, `OptionalColumn`, `Param`, `Repository`, `Save`, `Select`, `StoredProcedure`, `Transactional`, `Update` |
| `dev.meak.test` | `Captor`, `Mock`, `Spy` |
| `dev.meak.validation` | `AllElementsMandatory`, `EMail`, `LabelKey`, `Mandatory`, `MaxLength`, `MinLength`, `RegExpr`, `Validate` |

<!-- since:0.4.0 -->
## Validate a JSON request body

HTTP validation is included. Use `@RequestBody(validate = true)` on a DTO parameter of an HTTP controller. The default is off. Apply `@Mandatory` to required fields and `List<@EMail String>` to check individual addresses. Add `@AllElementsMandatory` to reject missing entries. For a rule across fields, put a custom annotation backed by `@Validate` on the DTO type. It runs after field checks pass. Errors return HTTP 400 before the controller runs, for example `{"errors":{"to[0]":["validation.email"]}}`. The key `$` refers to the whole body. This does not recursively validate nested DTOs.
<!-- end-since -->
