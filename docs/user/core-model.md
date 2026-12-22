# Core Model

[Documentation map](../../README.md)

MEAK applications are built from pages, frontlets, includes, model data, form data, and actions.

For a complete map of class, method, field, record-component, and parameter annotations, see the
[Annotation reference](annotations.md).

## Pages

A page is a Java controller annotated with `@Page`. It maps to a browser URL and renders a complete HTML document.
The programming model deliberately resembles older request/page models where a controller provides data and a template
uses it directly. At runtime, however, MEAK still runs as a SPA-style DOM application in the browser: navigation, action
calls, DOM updates, and refresh behavior are handled by MEAK instead of by handwritten REST clients or frontend state
code.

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

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head>
    <meta charset="UTF-8">
    <title>${product.name}</title>
</head>
<body>
    <h1>${product.name}</h1>
    <p>${product.description}</p>
</body>
</html>
```

Rules:

- `@Page` paths start with `/`.
- User-facing page URLs should end with `.html`.
- Page templates are complete HTML documents.
- By convention, `ProductPage.java` uses `ProductPage.html` in the same package.
- Page classes are discovered as framework components by supported runtimes.

## Model Data

`@ModelData` exposes values to the template.

```java
import dev.meak.ModelData;
import java.util.List;

@ModelData
List<Product> products() {
    return productService.findAll();
}
```

```html
<ul m:foreach="product:${products}">
    <li>${product.name}</li>
</ul>
```

The model key can be chosen in three ways:

```java
import dev.meak.ModelData;

@ModelData("customer")
Customer selectedCustomer() {
    return customerService.currentCustomer();
}

@ModelData(varName = "customer")
Customer selectedCustomer() {
    return customerService.currentCustomer();
}

@ModelData
Customer customer() {
    return customerService.currentCustomer();
}

@ModelData
Customer getCustomer() {
    return customerService.currentCustomer();
}
```

All four variants expose `${customer}`. `varName` is an explicit alias for `value` when you prefer a more readable
attribute name in examples or application code. Do not set both to different values.

With no explicit annotation value, MEAK uses the method name as the key. If the
method name starts with `get` followed by an uppercase character, MEAK uses the property name instead, so `getCustomer()`
becomes `customer`. This also applies when the controller method has MEAK parameters such as `@SharedValue`,
`@PathVariable`, or `@QueryParameter`.

`@ModelData` and `@FormData` methods may return `Optional<T>` or `Stream<T>`. MEAK unwraps `Optional` values and
materializes streams immediately as lists during controller processing; a stream is not transported lazily to the
browser.

`@ModelData` and form-initializing `@FormData` methods are loaded both when a page or frontlet is opened and after
actions by default. Use `load` when a value is only meaningful in one phase:

```java
import dev.meak.ModelData;
import dev.meak.ModelDataLoad;

@ModelData(value = "selectedStepId", load = ModelDataLoad.INITIAL)
Long selectedStepId() {
    return pipelineService.firstStepId().orElse(null);
}

@ModelData(value = "summary", load = ModelDataLoad.AFTER_ACTION)
Summary summary() {
    return pipelineService.currentSummary();
}
```

`INITIAL` is useful for default selections such as the first tab, first row, or first pipeline step. `AFTER_ACTION` is
useful for values that should only be calculated after a user action. `ALWAYS` is the default. On `@FormData`, `load`
only affects methods that initialize forms; action parameters still receive submitted form values normally.

## Actions

`@Action` marks methods that can be called from the template. Use `void` by default to stay here.
For example, after a deletion MEAK can refresh both a list and a separately calculated total.
[See how a single action refreshes several values](howtos.md#save-and-stay-on-the-same-page).

```java
import dev.meak.Action;
import dev.meak.ActionParameter;

@Action
void delete(@ActionParameter("id") long id) {
    productService.delete(id);
}
```

```html
<button m:action="delete">
    <m:parameter name="id" value="${product.id}"/>
    Delete
</button>
```

Common return behavior:

- `void`: stay on the current page or frontlet and refresh model data
- page class: navigate to that page
- frontlet class or frontlet response: update a frontlet container
- `ModalResponse`: open or close a modal dialog

See [Navigation and responses](navigation.md) for the complete navigation model.

## Parameters

Path variables from a page URL are available to model and action methods.

```java
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;

@Page("/orders/{orderId}.html")
class OrderPage {
    private final OrderService orderService;

    OrderPage(OrderService orderService) {
        this.orderService = orderService;
    }


    @ModelData
    Order order(@PathVariable("orderId") long orderId) {
        return orderService.findById(orderId);
    }
}
```

Action-specific parameters can be passed from templates with `m:parameter`.

```html
<button m:action="deleteLine">
    <m:parameter name="lineId" value="${line.id}"/>
    Delete line
</button>
```

## Frontlets

### When to use a frontlet

| What should happen? | Start with | Example |
| --- | --- | --- |
| Open a screen directly from a link | Page | A customer detail URL |
| Reuse markup with data from the surrounding controller | [Include](#includes) | A header |
| Refresh or replace a region with its own controller | [Frontlet container](#frontlet-containers) | The editor replaces the list |
| Keep the list visible while editing in a popup | [Modal](modals.md) | Save and reload the opener, or cancel |
| Perform one operation on the current view | Action | Recalculate a quote |
| Notify other views or clients | [Refresh event](events.md) | Update a second user's list |

A page alone is enough for a small form. A frontlet can open a modal. An edit that needs its own bookmark usually deserves a page.

A frontlet is a reusable UI controller annotated with `@Frontlet`. Frontlets render HTML fragments and can be embedded inside
pages or other frontlets.

```java
package example.products;

import dev.meak.ModelData;
import dev.meak.Frontlet;

@Frontlet
class ProductSummaryFrontlet {

    @ModelData
    String headline() {
        return "Products";
    }
}
```

`ProductSummaryFrontlet.html`

```html
<m:template xmlns:m="https://meak.dev/xsd">
    <h2>${headline}</h2>
</m:template>
```

Embed it:

```html
<m:frontlet name="ProductSummaryFrontlet"/>
```

or with a named container:

```html
<div m:frontlet-container="summary" m:default-frontlet="ProductSummaryFrontlet"></div>
```

Frontlet IDs default to the simple class name. Use an explicit ID if two frontlets would otherwise have the same name:

```java
import dev.meak.Frontlet;

@Frontlet("AdminProductSummary")
class ProductSummaryFrontlet {
}
```

## Frontlet Containers

Frontlet containers allow parts of a page to be replaced independently.

```html
<m:frontlet-container container-id="main" default-frontlet="ProductSummaryFrontlet"/>
```

Attribute syntax:

```html
<div m:frontlet-container="main" m:default-frontlet="ProductSummaryFrontlet"></div>
```

An action can target a container:

```html
<button m:action="showDetails" m:target-container="main">
    <m:parameter name="productId" value="${product.id}"/>
    Show details
</button>
```

Use `m:target-container` on ordinary HTML buttons and `target-container` on `<m:button>`. For a frontlet link inside a container, the enclosing container can supply the target. For a link outside one, either specify the target explicitly or supply a default via `@Frontlet(containerId = "main")`. With two containers, verify that the other view retains its contents after the click.

## Includes

Includes are reusable HTML fragments. Use them for shared markup such as headers, footers, and navigation when the
fragment does not need an independent frontlet controller.

```java
package example.layout;

import dev.meak.Include;

@Include("header")
class Header {
}
```

`Header.html`

```html
<header>
    <a m:page="/index.html">Home</a>
    <a m:page="/products.html">Products</a>
</header>
```

Use it:

```html
<m:include name="header"/>
```

Attribute syntax is equivalent:

```html
<header m:include="header"></header>
```

The value is an include key, not a free resource path. A template can only include fragments that an application has
explicitly registered with `@Include`. This is intentional: the annotation is the point where application code makes the
conscious decision that a fragment may be included, instead of allowing templates to walk arbitrary resource paths.

The included markup is initialized inside the surrounding page or frontlet. It may therefore contain MEAK links, action
buttons, parameters, and model expressions that belong to that surrounding controller. Choose frontlets when the fragment
needs its own controller logic, independent model data, or dynamic updates.
