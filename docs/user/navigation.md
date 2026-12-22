# Navigation and Responses

[Documentation map](../../README.md)

Navigation is core MEAK behavior. Pages, frontlets, links, forms, and actions all participate in the same navigation
model.

MEAK supports deep links like a server-rendered application and smooth client-side transitions like an SPA. A user can
open `/products/42.html` directly in the browser, but links, buttons, and actions inside the application do not need to
reload the whole page.

Template features often exist in two syntaxes:

- Attribute syntax, such as `<a m:page="/products.html">`. This keeps the template close to normal HTML and usually
  gives better previews in web design tools.
- Element syntax, such as `<m:a page="/products.html">`. This is useful when you prefer explicit framework tags or a
  more XML-like style.

## Page Links

Use `m:page` for direct navigation between MEAK pages. This does not call a server-side action method.

```html
<a m:page="/products.html">Products</a>
```

This is the recommended syntax for internal page navigation. MEAK updates browser history and loads the destination
through its own client-side navigation flow.

A normal HTML link still works:

```html
<a href="/products.html">Products</a>
```

Use normal `href` links when you intentionally want ordinary browser behavior or when linking outside the MEAK
application. Use `m:page` for MEAK page-to-page navigation.

Element syntax is also possible and normalizes to the same page-link behavior:

```html
<m:a page="/products.html">Products</m:a>
```

Prefer `m:page` on normal anchors unless the element syntax is clearly more readable in a specific template.

Buttons can link to pages too:

```html
<button m:page="/products.html">Products</button>
```

## Page URLs and Path Variables

A page declares its URL with `@Page`. Prefer a path variable for a record ID and query parameters for optional filters. See [Link to a record by ID](howtos.md#link-to-a-record-by-id).

```java
package example.products;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;

@Page("/products/{id}.html")
class ProductPage {
    private final ProductService productService;

    ProductPage(ProductService productService) {
        this.productService = productService;
    }


    @ModelData
    Product product(@PathVariable("id") long id) {
        return productService.findById(id);
    }
}
```

The URL `/products/42.html` loads `ProductPage` and passes `42` as `id`.

## Action Links and Buttons

Server-side action methods are triggered with `m:action`. Outside forms there are two common action controls:

- Actionlink: an `<a>` with `m:action`
- Action Button: a `<button>` with `m:action`

Actionlink:

```html
<a m:action="deleteProduct">
    <m:parameter name="productId" value="${product.id}"/>
    Delete
</a>
```

Element syntax:

```html
<m:action action="deleteProduct">
    <m:parameter name="productId" value="${product.id}"/>
    Delete
</m:action>
```

Action Button:

```html
<button m:action="deleteProduct">
    <m:parameter name="productId" value="${product.id}"/>
    Delete
</button>
```

```java
import dev.meak.Action;
import dev.meak.ActionParameter;

@Action
void deleteProduct(@ActionParameter("productId") long productId) {
    productService.delete(productId);
}
```

To stay here after saving, use `void`. MEAK normally reads the form and model data again from their providers.

An action name selects a method. Use `@ActionParameter` for input to that method.
To display a value after the action, return it explicitly from an action annotated with `@ModelData`
or provide a regular `@ModelData` method. For example, this action returns the trimmed search term.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;

@Action("search")
@ModelData("term")
String search(@ActionParameter("term") String submitted) {
    return submitted.strip();
}
```

<!-- since:0.5.1 -->
When refreshing the same controller, an explicit action result skips the matching model method.
Otherwise, the model method runs according to its load setting, even if an input has the same name.
An explicit `null` clears the value. Zero and `false` are ordinary values.
<!-- end-since -->

For example, after creating a product,
return a `PageResponse` with its new ID and read that ID with `@QueryParameter` in the model method.
Use an absent optional ID for a new product when zero is a valid ID.

Return types such as `PageResponse` and `FrontletResponse` are only evaluated after a server-side action invocation.
They are not used by plain page links or frontlet links.

Think about action results by target, not by where the action method lives. A page action can load a page or replace a
frontlet. A frontlet action can replace a frontlet or navigate the whole page.

When an action control has no explicit `m:target-container`, its surrounding context decides which controller receives
the action:

- Inside a frontlet container, the action is sent to the current frontlet.
- Outside a frontlet container, the action is sent to the current page.

If a frontlet action returns another frontlet and no target container is specified, the current frontlet container is
updated. To update a different frontlet container, set `m:target-container` on the action control or
`targetContainer(...)` on the `FrontletResponse`.

## Form Actions

Forms use `m:binding` for their data object and `m:action` on the submit control.

```html
<form m:binding="product">
    <input type="text" m:binding="name"/>
    <button type="submit" m:action="save">Save</button>
</form>
```

Framework element syntax is also available for form controls. It normalizes to normal HTML controls:

```html
<m:form binding="product">
    <m:input type="text" binding="name"/>
    <m:submit action="save">Save</m:submit>
</m:form>
```

The action method can then return `void`, a page class, `PageResponse`, a frontlet class, `FrontletResponse`, or
`ModalResponse`.

Form actions follow the same navigation rules as action links and action buttons. Validation is the important
difference: MEAK validates the submitted `@FormData` object before the action method runs. If validation fails, the action
method is not called, the user stays in the current page or frontlet, and the submitted values plus validation messages
remain available in the form.

**To save and stay here, use `void`.** Save through the service that the model and form providers read.
The [timesheet example](howtos.md#save-and-stay-on-the-same-page) shows how the form, list and total update together.
To fill in a draft without saving it, [return the form for this render](howtos.md#form-changes-disappear-after-an-action).

Choose a navigation response when the user should go somewhere else. For example, open a detail page after saving.

```java
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.PageResponse;

@Action
PageResponse save(@FormData("product") Product product) {
    productService.save(product);
    return PageResponse.of(ProductDetailsPage.class, "id", product.id());
}
```

A form inside a frontlet can also replace the current frontlet with a detail frontlet:

```java
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.FrontletResponse;

@Action
FrontletResponse save(@FormData("product") Product product) {
    productService.save(product);
    return FrontletResponse.of(ProductDetailsFrontlet.class, "id", product.id());
}
```

A form inside a modal usually returns `ModalResponse.close()` or `ModalResponse.close().reloadParent()`. If validation
fails, the modal stays open and displays validation messages like any other MEAK form.

## Return a Page Class

An action can return a page controller class.

```java
import dev.meak.Action;
import dev.meak.FormData;

@Action
Class<?> save(@FormData("product") Product product) {
    productService.save(product);
    return ProductListPage.class;
}
```

Use this when the destination page does not need path variables or query parameters.

The action may live on a page or on a frontlet. Returning a page class always navigates the page.

## Return `PageResponse`

Use `PageResponse` when the target page has path variables or query parameters.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.PageResponse;

@Action
PageResponse openProduct(@ActionParameter("productId") long productId) {
    return PageResponse.of(ProductPage.class, "id", productId);
}
```

With query parameters:

```java
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.PageResponse;

@Action
PageResponse search(@FormData("search") SearchCriteria search) {
    return new PageResponse(ProductSearchPage.class)
            .queryParameter("q", search.query())
            .queryParameter("page", 1);
}
```

`PageResponse` is the explicit, type-oriented way to navigate to a known MEAK page.

`PageResponse` can also be returned by a frontlet action. The result is still page navigation:

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.Frontlet;
import dev.meak.PageResponse;

@Frontlet
class CartFrontlet {

    @Action
    PageResponse checkout(@ActionParameter("cartId") long cartId) {
        return PageResponse.of(CheckoutPage.class, "cartId", cartId)
                .queryParameter("step", "address");
    }
}
```

## Return a Page URL

For page actions, returning a string that resolves to a known MEAK page URL can navigate to that page.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;

@Action
String openProductUrl(@ActionParameter("productId") long productId) {
    return "/products/" + productId + ".html";
}
```

Prefer `PageResponse` when the destination is a known page controller. It is easier to refactor and makes path variables
visible in Java.

## Return `PageUrlResponse`

Use `PageUrlResponse` when the action already has a concrete URL string.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.PageUrlResponse;

@Action
PageUrlResponse openReport(@ActionParameter("reportId") String reportId) {
    return new PageUrlResponse("/reports/" + reportId + ".html");
}
```

Use this sparingly for application navigation. Prefer `PageResponse` for known pages.

## Store Data On Responses

`PageResponse`, `PageUrlResponse`, and `FrontletResponse` can also write browser-side store data. This is useful when an
action should navigate and carry a small browser-side value into the next page or frontlet without adding a mutable
storage parameter to the action method.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.PageResponse;

@Action
PageResponse chooseTenant(@ActionParameter("tenantId") String tenantId) {
    return new PageResponse(TenantDashboardPage.class)
            .localStorage("selectedTenant", tenantId)
            .sessionStorage("lastTenant", tenantId)
            .clientState("tenantPanelOpen", true);
}
```

The store values are applied before MEAK renders the target page or frontlet. That means the target controller can read
them immediately with `@LocalStorage`, `@SessionStorage`, or `@ClientState`, and template expressions inside storage
bindings see the same values.

For `PageUrlResponse`, the same rule applies before the browser navigates to the concrete URL. This is useful for form
actions that create or update a browser-local key and then leave the current MEAK page.

## Frontlet Navigation

Frontlets are loaded into frontlet containers. A direct frontlet link or button changes the frontlet in a container
without calling an action method.

```html
<main m:frontlet-container="main" m:default-frontlet="ProductListFrontlet"></main>
```

A link can load another frontlet into a target container:

```html
<a m:frontlet="ProductDetailsFrontlet" m:target-container="main">
    <m:parameter name="productId" value="${product.id}"/>
    Details
</a>
```

A button can do the same:

```html
<button m:frontlet="ProductDetailsFrontlet" m:target-container="main">
    <m:parameter name="productId" value="${product.id}"/>
    Details
</button>
```

Framework element syntax:

```html
<m:a frontlet="ProductDetailsFrontlet" target-container="main">
    <m:parameter name="productId" value="${product.id}"/>
    Details
</m:a>
```

The frontlet receives the parameter with `@FrontletParameter`.

```java
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.ModelData;

@Frontlet
class ProductDetailsFrontlet {
    private final ProductService productService;

    ProductDetailsFrontlet(ProductService productService) {
        this.productService = productService;
    }


    @ModelData
    Product product(@FrontletParameter("productId") long productId) {
        return productService.findById(productId);
    }
}
```

## URL-Mounted Frontlets

A frontlet can also declare a URL and a container id:

```java
import dev.meak.Frontlet;
import dev.meak.ModelData;
import dev.meak.PathVariable;

@Frontlet(url = "/employees/{group}/list.html", containerId = "employees-list")
class EmployeeListFrontlet {

    @ModelData
    String group(@PathVariable("group") String group) {
        return group;
    }
}
```

When the current browser URL matches the frontlet URL, MEAK can mount that frontlet into the annotated container without a
`default-frontlet` attribute:

```html
<main m:frontlet-container="employees-list"></main>
```

For example, `/employees/workers/list.html` and `/employees/consultants/list.html` can load different matching
frontlets into the same page region, or one generic frontlet can read `group` with `@PathVariable`.

This is different from passing data to a frontlet link. Frontlets can read path variables from the current page URL even
without their own `url`. Use `@FrontletParameter` for values that belong to one frontlet instance, such as the selected
row id in a list. Use `@Frontlet(url = ..., containerId = ...)` when the browser URL itself decides which frontlet should
occupy a page region.

## Return a Frontlet Class

An action can return a frontlet controller class.

```java
import dev.meak.Action;

@Action
Class<?> showCreateForm() {
    return ProductFormFrontlet.class;
}
```

This updates the current target container. If the frontlet declares `containerId`, MEAK can use that metadata to select
the container.

A page action can also replace a frontlet. In that case, give the triggering element a target container:

```html
<button m:action="showDetails" m:target-container="main">
    Details
</button>
```

```java
import dev.meak.Action;

@Action
Class<?> showDetails() {
    return ProductDetailsFrontlet.class;
}
```

The `m:target-container` value must match a frontlet container ID on the current page.

## Return `FrontletResponse`

Use `FrontletResponse` when you need to pass parameters, choose a container, or reload frontlets.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.FrontletResponse;

@Action
FrontletResponse showProduct(@ActionParameter("productId") long productId) {
    return new FrontletResponse(ProductDetailsFrontlet.class)
            .frontletParameter("productId", productId)
            .targetContainer("main");
}
```

Shortcut:

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.FrontletResponse;

@Action
FrontletResponse showProduct(@ActionParameter("productId") long productId) {
    return FrontletResponse.of(ProductDetailsFrontlet.class, "productId", productId)
            .targetContainer("main");
}
```

You can also address a frontlet by its frontlet id or by a public frontlet URL. URL style is especially useful for
distributed applications, because the caller does not need the target frontlet class on its classpath.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.FrontletResponse;

@Action
FrontletResponse showProductByUrl(@ActionParameter("productId") long productId) {
    return new FrontletResponse("/product-summary?productId=" + productId)
            .targetContainer("main");
}
```

The target frontlet declares the URL:

```java
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.ModelData;

@Frontlet(url = "/product-summary", containerId = "main")
class ProductSummaryFrontlet {
    private final ProductService productService;

    ProductSummaryFrontlet(ProductService productService) {
        this.productService = productService;
    }


    @ModelData
    Product product(@FrontletParameter("productId") long productId) {
        return productService.findById(productId);
    }
}
```

The query parameters in the frontlet URL become frontlet parameters. The target frontlet reads them with `@FrontletParameter`,
not `@QueryParameter`, because they belong to the frontlet instance rather than the current page URL.

Nested frontlets can also read frontlet parameters from their containing frontlet. This is useful when an outer frontlet
establishes the surrounding context, such as the currently selected project or pipeline, and an inner frontlet only adds
its own more specific parameters.

A frontlet action can also update another frontlet container. Use a target container on the action control, or set it in
the response:

```html
<button m:action="showPreview" m:target-container="preview">
    Preview
</button>
```

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.FrontletResponse;

@Action
FrontletResponse showPreview(@ActionParameter("productId") long productId) {
    return FrontletResponse.of(ProductPreviewFrontlet.class, "productId", productId)
            .targetContainer("preview");
}
```

This replaces the frontlet in container `preview`; the frontlet that triggered the action can stay where it is.

## Return `ModalResponse`

Use `ModalResponse` when an action should open or close a modal dialog.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModalResponse;

@Action
ModalResponse editCustomer(@ActionParameter("customerId") long customerId) {
    return ModalResponse.open(EditCustomerModal.class)
            .parameter("customerId", customerId);
}
```

To save and close a modal:

```java
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModalResponse;

@Action
ModalResponse save(@FormData("customer") Customer customer) {
    customerService.save(customer);
    return ModalResponse.close().reloadParent();
}
```

`reloadParent()` reloads the page that opened the modal, or exactly the frontlet instance that opened it. It is not a
broadcast mechanism and it does not reload all frontlets of the same type. Use [events](events.md) when other clients or
unrelated visible UI parts need to refresh.

See [Modals](modals.md) for the full modal workflow.

## Deep Linking

Every `@Page` URL is a deep link. Users can bookmark it, open it directly, and use browser back/forward navigation.

Frontlet state is not automatically part of the URL. If a specific frontlet state must be shareable, model it through
page path variables, query parameters, or frontlet URL metadata.

A frontlet and a modal opened from it can both read the current page URL. On
`/orders/42/details.html?tab=history`, each can bind `@PathVariable("id")` and `@QueryParameter("tab")`
[directly in its model method](howtos.md#link-to-a-record-by-id). The page template can embed the frontlet
without copying the ID into a frontlet parameter.

```html
<m:frontlet name="OrderInfoFrontlet"/>
```

In `OrderInfoFrontlet.html`, the same applies to the dialog trigger.

```html
<button m:modal="OrderNoteModal">Note</button>
```

## Choosing the Right Tool

| Need | Use |
| --- | --- |
| Link to another MEAK page in HTML | `m:page` or `<m:a page="...">` |
| Link to another MEAK page from a button | `<button m:page="...">` |
| Decide the target view on the server before a page is selected | Optional [router](routers.md) with `@Router` and `@Route` |
| Trigger server logic from a link | `<a m:action="...">` or `<m:action action="...">` |
| Trigger server logic from a button | `<button m:action="...">` |
| Trigger server logic from a form | submit control with `m:action` |
| Let context choose the action controller | omit `m:target-container` |
| Send a frontlet result to a specific container | add `m:target-container="containerId"` or return `FrontletResponse.targetContainer(...)` |
| Stay on current page/frontlet | action returns `void` |
| Navigate to a known page without parameters | return `ProductListPage.class` |
| Navigate to a known page with parameters | return `PageResponse` |
| Navigate to an already-built URL | return `PageUrlResponse` |
| Load a frontlet into a container from HTML | `m:frontlet` with `m:target-container` |
| Load a frontlet from Java | return frontlet class |
| Load a frontlet with parameters/container control | return `FrontletResponse` |
| Open or close a modal dialog | `m:modal` or `ModalResponse` |

## `void` Actions

A `void` action does not mean "nothing changes". It means: stay on the current page or frontlet and refresh the current
model data.

For page actions, MEAK keeps the current URL. Path variables and query parameters from that URL are still available:

```java
import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;
import dev.meak.QueryParameter;
import java.util.List;

@Page("/products/{category}.html")
class ProductPage {
    private final ProductService productService;

    ProductPage(ProductService productService) {
        this.productService = productService;
    }


    @Action
    void refreshList() {
        productService.refresh();
    }

    @ModelData
    List<Product> products(
            @PathVariable("category") String category,
            @QueryParameter("sort") String sort) {
        return productService.find(category, sort);
    }
}
```

For frontlet actions, MEAK keeps the current page URL and the current frontlet parameters:

```java
import dev.meak.Action;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.ModelData;
import dev.meak.PathVariable;
import dev.meak.QueryParameter;
import java.util.List;

@Frontlet
class ProductListFrontlet {
    private final ProductService productService;

    ProductListFrontlet(ProductService productService) {
        this.productService = productService;
    }


    @Action
    void refresh() {
    }

    @ModelData
    List<Product> products(
            @PathVariable("category") String category,
            @QueryParameter("sort") String sort,
            @FrontletParameter("filter") String filter) {
        return productService.find(category, sort, filter);
    }
}
```

Internal authentication or authorization flows may use lower-level redirect responses. Application code should normally
use the navigation types above.
