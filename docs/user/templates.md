# Template Syntax

[Documentation map](../../README.md)

MEAK templates are plain HTML with MEAK attributes, MEAK tags, and expression language.

Pages use complete HTML documents. Frontlets use template fragments.

Many MEAK template features can be written in two equivalent styles:

- Attribute syntax keeps the markup close to ordinary HTML and usually previews better in design tools.
- Element syntax uses explicit `m:*` framework elements and can be preferable when you want a more XML-like template.

This documentation shows both styles where the choice matters. For a compact side-by-side reference, see
[Tags and attributes](tags-and-attributes.md).

## Expression Language

Expressions use `${...}`.

```html
<h1>${product.name}</h1>
<p>${product.description}</p>
<span>${count > 0 ? count + " items" : "No items"}</span>
```

Expressions can access model data, loop variables, and selected framework context values.
For example, `m:action="save"` selects the method and `<m:parameter name="status" value="draft"/>` supplies its input.
To display `${status}` after saving, expose it through [model data](navigation.md).
<!-- since:0.5.1 -->
Framework names such as `queryParams` have their own scope. If the application also declares
`@ModelData("queryParams")`, use `${_meak.model.queryParams}` for the application value
and `${queryParams.id}` for the URL parameter.
<!-- end-since -->

Expressions can be used in text content and in ordinary HTML attributes. MEAK does not give HTML attributes such as `data-id`
special meaning; it only replaces the `${...}` expression in the attribute value.

```html
<li data-id="${product.id}">${product.name}</li>
```

For attributes that make the browser load a resource immediately, use the `m:*` form so the browser does not request
the raw template expression before MEAK has initialized the page:

```html
<img m:src="/img/products/${product.image}" alt="${product.name}"/>
```

MEAK removes `m:src` during initialization and writes the evaluated value to the real `src` attribute.

### Client-Side Messages

MEAK loads the resolved message bundle during application startup and exposes it in templates as `messages`.

```html
<h1>${messages.customerListTitle}</h1>
<button>${messages['customer.form.save']}</button>
```

Use dot notation for simple keys and bracket notation for keys that contain dots or are computed dynamically.
Messages come from the same classpath property files that validation uses:

```properties
# messages.properties
customerListTitle=Customers
customer.form.save=Save customer
```

Locale-specific files use the Java language suffix, for example `messages_de.properties`.
Application `messages*.properties` files override the framework `default-messages*.properties` fallbacks with the same
rules as validation messages.

The documented public EL surface is:

- literals: strings, numbers, booleans, `null`, and `undefined`
- model values, loop variables, and selected framework context values
- property and index access with dot and bracket syntax
- arithmetic, comparison, boolean operators, parentheses, and ternary expressions
- built-in EL functions listed below, including nested function calls
- text interpolation and attribute interpolation with `${...}`

### Property and Index Access

Use dot notation for ordinary Java bean properties and bracket notation when the key or index is dynamic.

```html
<p>${user.name}</p>
<p>${user['name']}</p>
<p>${items[1]}</p>
<p>${items[index + 1]}</p>
<p>${lookup[selectedKey]}</p>
<p>${lookup[prefix + '_item'].label}</p>
```

Bracket expressions are useful when a map key is built from other model values. The result can be chained with normal
property access, as in `${lookup[prefix + '_item'].label}`.

### Operators and Conditions

Template expressions support arithmetic, comparison, boolean operators, parentheses, and ternary expressions.

```html
<p>${price * quantity}</p>
<p>${count > 0 ? count + " items" : "No items"}</p>
<section m:if="items[1] == 'beta' && notEmpty(user.name)">
    Content
</section>
```

Useful examples:

```html
<p>${toUpperCase(user.name)}</p>
<p>${default(user.email, "No email")}</p>
<p>${round(order.total, 2)}</p>
<p>${formatDate(order.createdAt, "en-US")}</p>
```

Function parameters can be expressions, and function calls can be nested:

```html
<p>${defaultValue(user.displayName, toUpperCase(user.login))}</p>
<p>${join(split(tagsText, ","), " / ")}</p>
```

Keep complex business rules in Java `@ModelData` methods. Use template expressions for presentation logic.

## Template shortcuts

Expressions read the JSON sent to the browser. For ordinary DTOs use instance fields or Java record components.
Private and inherited fields work. Static and transient fields are excluded. A getter alone does not publish a
property. For example, `getPieceClass()` without a field leaves `${sq.pieceClass}` empty.
Compute the value when you construct the view model. Exclude secrets from the model. MEAK has a separate enum
adapter that exposes public getters on enums with additional fields.

Inside `m:repeat="row:rows"`, a nested `m:repeat="sq:row.squares"` can read a list of records.
Each repeated square can be a drop target. A conditional child can be the drag source. Here `sq` has the
components `id`, `glyph`, `white` and `pieceClass`.

```html
<div m:repeat="sq:row.squares" id="sq-${sq.id}" m:drop="move(from, target='${sq.id}')">
  <span m:if="sq.white" class="${sq.pieceClass}" id="piece-${sq.id}" m:drag="from:${sq.id}">${sq.glyph}</span>
</div>
```

The action takes `@ActionParameter("from") String from` and `@ActionParameter("target") String target`.
Validate the move on the server. In a MEAK test import `dev.meak.test.dom.DragAndDrop` and call
`new DragAndDrop(doc.getElementById("piece-e2"), doc.getElementById("sq-e4")).doDragAndDrop()`.
Read the elements again after the action.

| Task | Expression |
| --- | --- |
| Count an already loaded list | `size(pending)`, `count(pending)` or `length(pending)` |
| Check emptiness | `isEmpty(pending)`, `notEmpty(pending)` |
| Compare and choose | `size(pending) > 0 ? 'New' : 'None'` |
| Show a localized date | `formatDate(order.createdAt, 'de-DE')` |
| Round a number | `round(amount, 2)` |

Use one badge for both states. Counting an existing list avoids an extra repository call. For a paged result,
`size` counts only loaded rows. Query the total separately when needed.

```html
<span id="pending-count" class="count ${isEmpty(pending) ? 'muted' : 'highlight'}">${size(pending)}</span>
```

`formatDate` uses browser date handling. A bare ISO calendar date keeps its day across time zones.
For calendar dates such as birthdays, keep `LocalDate` in the model and format a display value with
Java `DateTimeFormatter` in the view mapper. Use Java `NumberFormat` for locale-specific separators or currency.
Rounding alone does not localize a number.

## Shared layout and validation styles

Put shared CSS in `src/main/resources/public/css/app.css`. Link it from each page and the custom login template.
Register a header fragment with `@Include("header")` from `dev.meak.Include` on a class named `Header` with a
matching `Header.html`. Use `<m:include name="header"/>` for markup bound to the surrounding controller.
Use a frontlet for independent state.

```html
<link rel="stylesheet" href="/css/app.css"/>
```

`<m:message message-for="email"/>` keeps its tag and receives text. Target it directly in CSS.
The form summary contains `ul.error`. Keep the shell's technical message area visible even on pages without forms.

```css
m\:message { display: block; color: #a32119; }
m\:global-messages ul.error { color: #a32119; background: #fff1ef; }
#system-messages > .error { padding: .75rem; color: #761b14; background: #fff1ef; }
```

## Built-in EL Functions

MEAK includes a set of expression-language functions for common template work. These are built into the browser runtime.

String functions:

| Function | Use |
| --- | --- |
| `toUpperCase(str)` | Converts a string to uppercase. |
| `toLowerCase(str)` | Converts a string to lowercase. |
| `trim(str)` | Removes leading and trailing whitespace. |
| `substring(str, start, end)` | Returns part of a string. |
| `replace(str, search, replacement)` | Replaces the first matching string fragment. |
| `split(str, separator)` | Splits a string into an array. |
| `join(array, separator)` | Joins an array into a string. |

Collection and object functions:

| Function | Use |
| --- | --- |
| `length(value)` | Returns length or size for strings, arrays, maps, sets, or objects. |
| `size(value)` | Alias for `length(value)`. |
| `count(value)` | Alias for `length(value)`. |
| `empty(value)` | Returns `true` for `null`, empty strings, empty arrays, empty maps, or empty sets. |
| `isEmpty(value)` | Alias for `empty(value)`. |
| `notEmpty(value)` | Returns `true` for non-empty strings, arrays, maps, or sets. |
| `contains(container, value)` | Checks strings, arrays, or object values. |
| `keys(object)` | Returns object keys. |
| `values(object)` | Returns object values. |
| `hasKey(object, key)` | Checks whether an object owns a key. |
| `flatMap(value, path)` | Extracts nested values from one object or an array of objects. |
| `filter(array, property, value)` | Filters an array by property equality. |
| `arrayOf(first, last)` | Creates an integer array from `first` to `last`, inclusive. |

Number functions:

| Function | Use |
| --- | --- |
| `round(value)` | Rounds to the nearest integer. |
| `round(value, digits)` | Rounds to the given number of decimal places. |
| `floor(value)` | Rounds down. |
| `ceil(value)` | Rounds up. |
| `abs(value)` | Returns the absolute value. |
| `sum(...)` | Adds numeric values or numeric values inside arrays. |

Date and time functions:

| Function | Use |
| --- | --- |
| `formatDate(date, locale)` | Formats a date with medium date style. |
| `formatDateTime(date, locale)` | Formats date and time with medium date style and short time style. |
| `formatTime(date, locale)` | Formats time with short time style. |
| `year(date)` | Extracts the year. |
| `month(date)` | Extracts the month number, starting at `1`. |
| `day(date)` | Extracts the day of month. |
| `hour(date)` | Extracts the hour. |
| `minute(date)` | Extracts the minute. |

Fallback functions:

| Function | Use |
| --- | --- |
| `default(value, fallback)` | Returns `fallback` when `value` is `null`, an empty string, or an empty array. |
| `defaultValue(value, fallback)` | Alias for `default(value, fallback)`. |

Security display functions:

| Function | Use |
| --- | --- |
| `isUserInRole(role)` | Returns `true` when the current authenticated user has the named role. |
| `isUserInRoles(role, ...)` | Returns `true` when the current authenticated user has at least one of the named roles. Also accepts an array. |

These functions run in the browser and are only for presentation logic, usually with `m:if`. They can hide or show
controls, but hidden frontend markup is not access control. Protect the page, frontlet, action, parameter, or DTO with
`@Authenticated` or `@Roles` whenever the operation itself must be restricted.

Examples:

```html
<h2>${default(product.name, "Unnamed product")}</h2>
<p>${toUpperCase(user.lastName)}, ${user.firstName}</p>
<p>${count(products)} products</p>
<p m:if="${notEmpty(products)}">Products are available.</p>
<button m:if="isUserInRole('ADMIN')" m:action="rebuildIndex">Rebuild index</button>
<p>Total: ${round(sum(order.lines), 2)}</p>
<p>Created: ${formatDateTime(order.createdAt, "en-US")}</p>
```

Custom EL functions are an advanced extension topic. Project code can register browser-side functions with
`MEAK.addElFunction(name, functionRef)` before templates using that function are initialized. See
[Custom JavaScript and custom EL functions](advanced/custom-javascript.md) when you need project-specific template
functions.

## Iteration

Use `m:foreach` to repeat the content of an element. Attribute syntax:

```html
<ul m:foreach="product:${products}">
    <li>${productIndex + 1}. ${product.name}</li>
</ul>
```

In attribute syntax, the content of the host element is repeated. The host element itself is not repeated.

Element syntax:

```html
<ul>
    <m:foreach var="product" array="${products}">
        <li data-id="${product.id}">${productIndex + 1}. ${product.name}</li>
    </m:foreach>
</ul>
```

MEAK adds an index variable by appending `Index` to the loop variable name. In the example above, the index is
`productIndex`.

Use element syntax or `m:repeat` when attributes of the repeated element depend on the loop item:

```html
<li m:repeat="product:${products}">
    ${product.name}
</li>
```

## Conditions

Attribute syntax:

```html
<p m:if="${notEmpty(products)}">Products are available.</p>
<p m:if="${empty(products)}">No products found.</p>
```

Element syntax:

```html
<m:if condition="${notEmpty(products)}">
    <p>Products are available.</p>
</m:if>
```

Expressions can often be written without `${...}` when the attribute expects an expression:

```html
<p m:if="notEmpty(products)">Products are available.</p>
```

## Navigation

Use `m:page` for MEAK navigation. Attribute syntax:

```html
<a m:page="/products.html">Products</a>
```

Element syntax:

```html
<m:a page="/products.html">Products</m:a>
```

Use `m:action` for controller actions. Action Button:

```html
<button m:action="save">Save</button>
```

Actionlink:

```html
<a m:action="save">Save</a>
```

Framework action element:

```html
<m:action action="save">Save</m:action>
```

Pass parameters with `m:parameter`:

```html
<button m:action="delete">
    <m:parameter name="productId" value="${product.id}"/>
    Delete
</button>
```

Simple drag-and-drop actions use `m:drag` and `m:drop`:

```html
<span m:drag="from:${field}">Piece</span>
<div m:drop="move(from, target='${targetField}')">Target</div>
```

```java
import dev.meak.Action;
import dev.meak.ActionParameter;

@Action
void move(@ActionParameter("from") String from, @ActionParameter("target") String target) {
}
```

Read [Drag and drop](drag-and-drop.md) for the full behavior and test support.

## Frontlets and Includes

Short frontlet tag:

```html
<m:frontlet name="CartFrontlet"/>
```

Container attribute syntax:

```html
<div m:frontlet-container="cart" m:default-frontlet="CartFrontlet"></div>
```

Includes:

```html
<m:include name="header"/>
```

Include attribute syntax:

```html
<header m:include="header"></header>
```

The include value is a registered include key, not a free resource path. Only fragments exposed by an `@Include`
controller can be referenced from templates. This is intentional: application code has to explicitly allow a fragment to
be included, and templates cannot browse to arbitrary HTML resources.

Includes are initialized inside the surrounding page or frontlet. They are for markup reuse, but the included markup may
still contain MEAK links, action buttons, parameters, and model expressions that belong to that surrounding controller.
Use frontlets when the fragment needs its own controller, model data, or independently replaceable state.

Frontlet container element syntax:

```html
<m:frontlet-container container-id="content" default-frontlet="DashboardFrontlet"/>
```

Attribute syntax:

```html
<main m:frontlet-container="content" m:default-frontlet="DashboardFrontlet"></main>
```

## Forms

Form fields use `m:binding`.

Attribute syntax:

```html
<form m:binding="user">
    <input type="text" m:binding="firstName"/>
    <input type="email" m:binding="email"/>
    <button type="submit" m:action="saveUser">Save</button>
</form>
```

Framework element syntax:

```html
<m:form binding="user">
    <m:input type="text" binding="firstName"/>
    <m:input type="email" binding="email"/>
    <m:submit action="saveUser">Save</m:submit>
</m:form>
```

Validation messages:

```html
<div m:message-for="email"></div>
<m:global-messages/>
```

## Static Assets

Static resources such as CSS, images, and fonts belong under:

```text
src/main/resources/public/
```

Reference them without `/public`:

```html
<link rel="stylesheet" href="/css/app.css"/>
<img src="/images/logo.png" alt="Logo"/>
```

JavaScript needs special care in MEAK because pages and frontlets are inserted dynamically in an SPA-style runtime. Avoid
adding ordinary `<script>` tags inside page and frontlet templates until the JavaScript integration for that use case is
documented.
