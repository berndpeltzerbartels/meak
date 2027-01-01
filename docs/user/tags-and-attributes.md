# Tags and Attributes

[Documentation map](../../README.md)

MEAK templates are HTML plus framework attributes, framework elements, and expression language. Most framework behavior
has an attribute form and an element form.

- Attribute syntax adds an `m:*` attribute to ordinary HTML. It keeps templates close to browser-previewable HTML.
- Element syntax uses explicit `m:*` framework elements. It is useful when you prefer XML-like structure or need a
  wrapper that does not become part of the final HTML.

Expression language also works in ordinary HTML attributes. For example, `data-id="${product.id}"` writes a normal
HTML `data-id` attribute. MEAK does not interpret `data-*` attributes; they remain available for browser APIs, CSS, or
your own JavaScript.

For resource attributes that the browser would load immediately, use the MEAK-prefixed form. This avoids requests such as
`/img/${file}` before MEAK has evaluated the template:

```html
<img m:src="/img/products/${product.image}" alt="${product.name}"/>
```

During initialization MEAK removes `m:src` and sets the real `src` attribute.

## Conditions

Use `m:if` to conditionally render an element.

Attribute syntax wraps the host element in the condition:

```html
<section m:if="notEmpty(products)">
    <h2>Products</h2>
</section>
```

Element syntax renders the children only when the condition is true:

```html
<m:if condition="notEmpty(products)">
    <section>
        <h2>Products</h2>
    </section>
</m:if>
```

The condition is an EL expression. You can write `${...}`, but attributes that expect an expression usually do not need
the wrapper.

## Iteration

Use `m:foreach` to repeat the content of an element.

```html
<ul m:foreach="product:products">
    <li>${productIndex + 1}. ${product.name}</li>
</ul>
```

The host element is created once; only its content is repeated. MEAK adds an index variable by appending `Index` to the
loop variable name. In the example above, the index is `productIndex`.

Element syntax:

```html
<ul>
    <m:foreach var="product" array="products">
        <li data-id="${product.id}">${product.name}</li>
    </m:foreach>
</ul>
```

Use `m:repeat` when the repeated element itself needs item-specific attributes:

```html
<li m:repeat="product:products" data-id="${product.id}">
    ${product.name}
</li>
```

## Page Navigation

Use `m:page` for client-side MEAK page navigation.

```html
<a m:page="/products.html">Products</a>
<button m:page="/products.html">Products</button>
```

Element syntax:

```html
<m:a page="/products.html">Products</m:a>
<m:button page="/products.html">Products</m:button>
```

Plain page links and buttons navigate directly. They do not call a server-side action.

## Actions

Use `m:action` to call an `@Action` method.

```html
<a m:action="delete">Delete</a>
<button m:action="save">Save</button>
```

Action links and action buttons are standalone controls. They call an action directly; you do not have to wrap them in a
`<form>` unless you want to submit form data.

Element syntax for an action link:

```html
<m:action action="save">Save</m:action>
```

Element syntax for an action button:

```html
<m:button action="save">Save</m:button>
```

`m:action` is supported on action links and action buttons. Outside a form, the action is a page or frontlet action.
Inside a form, it submits the form with that action.

If a refresh changes the resolved action, its parameters or its target container between pressing the mouse
button and clicking, MEAK ignores that click. This can happen when a live list changes order. Pass a stable record
identifier as an action parameter. A row index alone can refer to a different record after sorting. For destructive
actions, ask the user to confirm the specific record.

Pass action parameters with child tags:

```html
<button m:action="delete">
    <m:parameter name="productId" value="${product.id}"/>
    Delete
</button>
```

When `value` is omitted, MEAK uses the text content of `<m:parameter>` as the value. Use the `value` attribute for
short expressions and the text form when the value is easier to read as element content.

```html
<m:action action="search">
    <m:parameter name="query">${searchText}</m:parameter>
    Search
</m:action>
```

### Drag and Drop Actions

Use `m:drag` and `m:drop` for simple drag-and-drop actions. The drag element defines one value and gives it a name.
The drop element calls an action and can use that name as an action argument.

```html
<span m:drag="from:${field}">Piece</span>
<div m:drop="move(from, target='${targetField}')">Target</div>
```

```java
import dev.meak.Action;
import dev.meak.ActionParameter;

@Action
void move(@ActionParameter("from") String from, @ActionParameter("target") String target) {}
```

Read [Drag and drop](drag-and-drop.md) for the full behavior, examples, and integration-test support.

## Modals

Use `m:modal` on a button or link to open a modal dialog.

```html
<button m:modal="EditCustomerModal">Edit</button>
```

Pass modal parameters with child `m:parameter` elements. The modal receives them with `@ModalParameter`.

```html
<button m:modal="EditCustomerModal">
    <m:parameter name="customerId" value="${customer.id}"/>
    Edit
</button>
```

Simple modal paths are also supported:

```html
<a m:modal="/customers/edit">Edit customer</a>
```

If a modal path contains a query string, the values are modal parameters and the modal reads them with `@ModalParameter`:

```html
<a m:modal="/customers/edit?customerId=${customer.id}">Edit customer</a>
```

For dynamic values, prefer the modal id plus `m:parameter`. Read [Modals](modals.md) for validation, close behavior,
and reloading the page or frontlet that opened the modal.

## Frontlets

Use frontlet containers to host replaceable frontlet content.

```html
<main m:frontlet-container="main" m:default-frontlet="ProductListFrontlet"></main>
```

Element syntax:

```html
<m:frontlet-container container-id="main" default-frontlet="ProductListFrontlet"/>
```

Add `m:scroll-to-top="true"` to an attribute-style frontlet container when switching the container to another
frontlet should scroll the browser window back to the top. The initial default-frontlet load does not scroll; the scroll
happens when the user opens another frontlet in that container.

```html
<main m:frontlet-container="main"
      m:default-frontlet="ProductListFrontlet"
      m:scroll-to-top="true"></main>
```

With element syntax the same option is written as `scroll-to-top="true"` on `<m:frontlet-container>`.

Short frontlet include syntax creates a container whose default frontlet is the given frontlet:

```html
<m:frontlet name="CartFrontlet"/>
```

Load another frontlet into a container with `m:frontlet` and `m:target-container`:

```html
<a m:frontlet="ProductDetailsFrontlet" m:target-container="main">
    Details
</a>

<button m:frontlet="ProductDetailsFrontlet" m:target-container="main">
    Details
</button>
```

Element syntax:

```html
<m:a frontlet="ProductDetailsFrontlet" target-container="main">
    Details
</m:a>

<m:button frontlet="ProductDetailsFrontlet" target-container="main">
    Details
</m:button>
```

Pass frontlet parameters with `m:parameter`. The target frontlet receives them with `@FrontletParameter`.

```html
<a m:frontlet="ProductDetailsFrontlet" m:target-container="main">
    <m:parameter name="productId" value="${product.id}"/>
    Details
</a>
```

Frontlet targets can also carry query parameters, for example `m:frontlet="/product-summary?productId=42"`. These
values are frontlet parameters and are also read with `@FrontletParameter`.

A nested frontlet can read frontlet parameters from its containing frontlet as well as its own parameters. If both define
the same key, the parameter supplied directly to the nested frontlet is used.

For `m:default-frontlet`, prefer query parameters such as
`m:default-frontlet="ProductDetailsFrontlet?productId=${product.id}"`. This makes it clear that the parameters belong
only to that default frontlet. Child `<m:parameter>` elements are still supported, but they are interpreted as default
frontlet parameters and are not reused when another frontlet is opened in the same container.

While the default frontlet is active, a parent refresh evaluates its template parameters again.
An action returning `void` keeps this behavior. An explicit `FrontletResponse` that selects a frontlet
or sets its parameters takes control of the container, even when it targets the current frontlet.
Subsequent parent actions and refreshes preserve that selection until another navigation or the container is recreated.

A frontlet template reads its own model first, then its enclosing frontlet or page model. This also applies
immediately after a frontlet action and when a nested frontlet receives its own update event.
If a page action leaves the binding unchanged, MEAK combines the latest frontlet model with the updated
page values. A changed default target or changed default parameters trigger a new model request.

## Includes

Use includes for shared markup fragments when the fragment does not need its own frontlet controller.

```html
<header m:include="header"></header>
```

Element syntax:

```html
<m:include name="header"/>
```

The value is the key of an include registered with `@Include`, not an arbitrary resource path. Templates cannot include
files by moving through resource directories; application code must explicitly expose each reusable fragment with the
annotation.

The included markup is initialized in the surrounding page or frontlet. It may contain MEAK links, action buttons,
parameters, and model expressions that belong to that surrounding controller. Use frontlets when the fragment needs its
own controller, model data, or independently replaceable state.

## Forms

Use `m:binding` on a form to load and submit form data. The standard HTML controls and the `m:*` element syntax
below are equivalent. Prefer the attribute syntax when you want good previews in HTML design tools; prefer the element
syntax when you want stricter MEAK-specific markup.

```html
<form m:binding="product">
    <input type="text" m:binding="name"/>
    <textarea m:binding="description"></textarea>
    <select m:binding="categoryId">
        <option value="${category.id}" m:repeat="category:categories">${category.name}</option>
    </select>
    <input type="file" m:binding="attachment"/>
    <input type="checkbox" m:binding="active"/>
    <input type="checkbox" m:binding="tags" value="new"/>
    <input type="checkbox" m:binding="tags" value="sale"/>
    <input type="radio" m:binding="status" name="status" value="DRAFT"/>
    <input type="radio" m:binding="status" name="status" value="PUBLISHED"/>
    <button m:action="save">Save</button>
</form>
```

Element syntax:

```html
<m:form binding="product">
    <m:input type="text" binding="name"/>
    <m:textarea binding="description"/>
    <m:select binding="categoryId">
        <option value="${category.id}" m:repeat="category:categories">${category.name}</option>
    </m:select>
    <m:input type="file" binding="attachment"/>
    <m:checkbox binding="active"/>
    <m:checkbox binding="tags" value="new"/>
    <m:checkbox binding="tags" value="sale"/>
    <m:radio binding="status" name="status" value="DRAFT"/>
    <m:radio binding="status" name="status" value="PUBLISHED"/>
    <m:submit action="save">Save</m:submit>
</m:form>
```

`m:submit` starts a form action without requiring a separate `m:action` attribute. The action receives the submitted
form object through `@FormData`.

To submit a form as soon as a field changes, name the action with `m:onchange-action` on the form. A select that
loads a record directly is a typical case:

```html
<form m:binding="profileLoad" m:onchange-action="loadProfile">
    <select id="profile" m:binding="profileId">
        <option id="profile-${profile.id}" value="${profile.id}" m:repeat="profile:profiles">${profile.name}</option>
    </select>
</form>
```

Element syntax:

```html
<m:form binding="profileLoad" onchange-action="loadProfile">
    ...
</m:form>
```

MEAK submits the form with that action on the browser's `change` event of any bound field, so a text field submits when
it loses focus, not on every keystroke. Validation and the action response work as for a submit button. A change that
arrives while the form is refreshing or while the previous change action is still running is submitted once afterwards
with the latest values. `m:onchange-action` is only supported on `<form>` and `<m:form>`.

In an integration test, use `((SelectElement) doc.getElementById("profile")).setValue("42")` or
`((OptionElement) doc.getElementById("profile-42")).select()` to simulate a user changing the selection.
Both types are in `dev.meak.test.dom`. Rendering a value from the model does not submit the form.

A file input is submitted as multipart form data. The matching Java form field or action parameter must be annotated
with `@Upload`; see [File uploads](forms-and-validation.md#file-uploads) for supported Java types and upload limits.

When multiple controls use the same binding, MEAK submits all selected values for that binding. Use that for checkbox
groups or any repeated form value that should arrive as a collection:

```html
<input type="checkbox" m:binding="tags" value="new"/>
<input type="checkbox" m:binding="tags" value="sale"/>
```

Equivalent element syntax:

```html
<m:checkbox binding="tags" value="new"/>
<m:checkbox binding="tags" value="sale"/>
```

```java
import java.util.List;

class Product {
    private List<String> tags;

    List<String> getTags() {
        return tags;
    }

    void setTags(List<String> tags) {
        this.tags = tags;
    }
}
```

## Validation Messages

Use `m:message-for` for field messages.

```html
<span m:message-for="name"></span>
```

Element syntax:

```html
<m:message message-for="name"/>
```

**Place `<m:global-messages/>` inside the bound form it summarizes.** Global means all validation
messages for that form that have a summary text. A page with two forms can have two independent
summaries. Technical errors such as a failed HTTP request use the separate system area.

```html
<form m:binding="customer">
    <m:global-messages/>
    <input type="text" m:binding="name"/>
    <button m:action="save">Save</button>
</form>
```

When messages are present, MEAK inserts a generated `<ul class="error">` with one `<li class="error">` per message into
the element. Style `.error` or use selectors such as `m\:global-messages ul.error` when you want to target the
generated list specifically.

The browser shell provides `#system-messages` for technical failures such as a lost connection, even on pages
without forms. Keep this area separate from the form. See [form errors, system messages and toasts](forms-and-validation.md#form-errors-system-messages-and-toasts).

Use `m:error-class` together with `m:binding` when a field or label should receive a CSS class on validation error:

```html
<input m:binding="name" m:error-class="error"/>
<label for="name" m:binding="name" m:error-class="error">Name</label>
```

Use `m:error-binding` when the element should react to a field error but is not itself bound as a form control. Use
`m:error-style` when an inline style should be applied instead of, or in addition to, a CSS class:

```html
<label for="name"
       m:error-binding="name"
       m:error-class="error-label"
       m:error-style="color: red; font-weight: bold">
    Name
</label>
```

`m:error-binding` is evaluated relative to the current form binding, just like `m:message-for`. The style or class is
applied while the last form action has a validation message for that field.

## Dynamic Classes

Use `m:selection-class` and `m:selection-group` for selection styling when MEAK should manage the selected CSS class.
Put `m:selection-group` on the surrounding element and `m:selection-class` on each selectable child. MEAK keeps one
selected element per group.

```html
<nav m:selection-group>
    <a m:selection-class="active" m:page="/products.html">Products</a>
    <a m:selection-class="active" m:page="/orders.html">Orders</a>
</nav>
```

For HTML preview tools you can also write the attributes without the `m:` prefix. MEAK normalizes both forms:

```html
<nav selection-group>
    <a selection-class="active">Products</a>
    <a selection-class="active">Orders</a>
</nav>
```

## Client State

Client-side storage binding is available, but it is not required for normal server-backed applications. Use it only when
state should intentionally live in the browser.

```html
<section m:storage-binding="localStorage">
    <span>${defaultValue(localStorage.cart.count, '0')}</span>
</section>
```

Element syntax wraps the content that should be refreshed when that store changes:

```html
<m:storage-binding store="localStorage">
    <span>${defaultValue(localStorage.cart.count, '0')}</span>
</m:storage-binding>
```

Supported stores are `localStorage`, `sessionStorage`, and `clientState`.

MEAK does not send the whole browser store to the server. It sends the keys that the current page or frontlet declares
through controller parameters such as `@LocalStorage("cart")` or `@SessionStorage("wizard")`. Storage parameters are
written back after an action, so mutable DTO-like values can be updated in the action and persisted in the browser.

## Raw Content

`m:raw` inserts its content without normal MEAK handling. Use it rarely, for content that is already trusted and already
prepared as HTML.

```html
<m:raw>
    <strong>Trusted HTML</strong>
</m:raw>
```

Use `text="true"` to insert the raw content as plain text:

```html
<m:raw text="true"><strong>Shown as text</strong></m:raw>
```

## Element Required Attributes

Check mandatory attributes in context. For `<m:frontlet-container>`, `container-id` names the region. Omit `default-frontlet` to start empty. On a regular element, `m:default-frontlet` and `m:scroll-to-top` require `m:frontlet-container` on that element. For example, `<div m:default-frontlet="List"></div>` lacks its container declaration.

For `<m:button>` pick the intended operation. A button without a page, frontlet, modal or action has no MEAK operation. Providing one attribute alone does not establish that the referenced controller exists or the target can be resolved. Check [frontlet targeting](core-model.md#frontlet-containers) and run `./gradlew meakValidate --all-errors`. Test the resulting interaction too.

Some framework elements need one or more attributes so MEAK can bind them to a controller method, model value, or target
container. The template validator reports these cases during the build.

| Element | Required attributes |
| --- | --- |
| `<m:a>` | One of `page`, `frontlet`, or `modal` |
| `<m:action>` | `action` |
| `<m:button>` | One of `page`, `frontlet`, `modal`, or `action` |
| `<m:checkbox>` | `binding` |
| `<m:foreach>` | `var` and `array` |
| `<m:form>` | `binding` |
| `<m:frontlet>` | `name` |
| `<m:frontlet-container>` | `container-id` |
| `<m:if>` | `condition` |
| `<m:include>` | `name` |
| `<m:input>` | `binding` |
| `<m:message>` | `message-for` |
| `<m:parameter>` | `name`; `value` is optional because the element text can be used as the value |
| `<m:radio>` | `binding` |
| `<m:select>` | `binding` |
| `<m:storage-binding>` | `store`, one of `localStorage`, `sessionStorage`, or `clientState` |
| `<m:submit>` | `action` |
| `<m:textarea>` | `binding` |

`<m:global-messages>` and `<m:raw>` do not require attributes. `<m:raw>` supports optional `text="true"` when the
content should be inserted as plain text instead of trusted HTML.

## Template fragments and logout

Use [`<m:template>` for a frontlet fragment](core-model.md#when-to-use-a-frontlet).
For a sign-out button, see [`m:logout` and the current browser session](security.md#sign-out-of-the-current-browser).

## Quick Reference

| Behavior | Attribute syntax | Element syntax |
| --- | --- | --- |
| Conditional rendering | `m:if="condition"` | `<m:if condition="condition">` |
| Iterate content | `m:foreach="item:items"` | `<m:foreach var="item" array="items">` |
| Repeat element | `m:repeat="item:items"` | use `<m:foreach>` around the element |
| Page link | `<a m:page="/page.html">` | `<m:a page="/page.html">` |
| Page button | `<button m:page="/page.html">` | `<m:button page="/page.html">` |
| Action link | `<a m:action="save">` | `<m:action action="save">` |
| Action button | `<button m:action="save">` | `<m:button action="save">` |
| Parameter | `<m:parameter name="id" value="${id}">` | same |
| Frontlet link | `<a m:frontlet="DetailsFrontlet">` | `<m:a frontlet="DetailsFrontlet">` |
| Frontlet button | `<button m:frontlet="DetailsFrontlet">` | `<m:button frontlet="DetailsFrontlet">` |
| Frontlet container | `m:frontlet-container="main"` | `<m:frontlet-container container-id="main">` |
| Default frontlet | `m:default-frontlet="ListFrontlet"` | `default-frontlet="ListFrontlet"` |
| Scroll frontlet container to top on frontlet switch | `m:scroll-to-top="true"` | `scroll-to-top="true"` |
| Include | `m:include="header"` | `<m:include name="header">` |
| Form | `<form m:binding="product">` | `<m:form binding="product">` |
| Input | `<input m:binding="name">` | `<m:input binding="name">` |
| Textarea | `<textarea m:binding="text">` | `<m:textarea binding="text">` |
| Select | `<select m:binding="category">` | `<m:select binding="category">` |
| Checkbox | `<input type="checkbox" m:binding="active">` | `<m:checkbox binding="active">` |
| Radio | `<input type="radio" m:binding="status">` | `<m:radio binding="status">` |
| Submit form | `<button m:action="save">` | `<m:submit action="save">` |
| Submit form on field change | `<form m:binding="product" m:onchange-action="save">` | `<m:form binding="product" onchange-action="save">` |
| Field message | `m:message-for="name"` | `<m:message message-for="name">` |
| Global messages | none | `<m:global-messages>` |
| Error class | `m:error-class="error"` | none |
| Error binding | `m:error-binding="name"` | none |
| Error style | `m:error-style="color: red"` | none |
| Selection group | `m:selection-group` or `selection-group` | none |
| Selection class | `m:selection-class="active"` or `selection-class="active"` | none |
| Storage binding | `m:storage-binding="localStorage"` | `<m:storage-binding store="localStorage">` |
| Raw content | none | `<m:raw>` |
