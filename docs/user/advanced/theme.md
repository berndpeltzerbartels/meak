# MEAK Theme

[Documentation map](../../../README.md) | [Advanced topics](README.md)

`meak-theme` is the optional default design layer for MEAK applications. It is meant for developers who want a presentable
application quickly without designing navigation, forms, grid layout, labels, and validation messages by hand.

The preferred path is:

- add one dependency
- write `xt:*` tags for standard pages
- customize colors, radius, spacing, or logo only when needed

Write normal HTML only when the generated standard structure is not enough.

## Add The Dependency

Add `meak-theme` next to your runtime dependency.

`build.gradle` for MEAK Boot:

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.8.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot" // or meak-spring
    implementation "dev.meak:meak-theme"
}
```

`build.gradle` for Spring:

```groovy
plugins {
    id "java"
    id "org.springframework.boot" version "3.3.0"
    id "io.spring.dependency-management" version "1.1.5"
    id "dev.meak.plugin" version "0.8.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "org.springframework.boot:spring-boot-starter-web"
    implementation "dev.meak:meak-spring"
    implementation "dev.meak:meak-theme"
}
```

You do not have to add `<link rel="stylesheet">` tags. MEAK automatically adds CSS files from classpath `public`
resources to the root page. MEAK itself provides replaceable `public/default-main.css` with basic runtime styles such as
modal layout, toast messages, and built-in login form layout.

When you add `meak-theme`, the theme module contributes these additional public CSS resources:

- `public/default-theme.css`: variables for colors, spacing, typography, and control sizes. Override `--font-family` in `public/theme.css` to change the system font stack used by text and form controls.
- `public/meak.css`: layout, navigation, forms, tables, messages, and component styling

Applications that use `meak-theme` can additionally create `src/main/resources/public/theme.css` for small local
overrides. The common order is:

1. `public/default-theme.css`
2. `public/default-main.css`
3. `public/meak.css`
4. other application CSS files
5. `public/theme.css`

`default-main.css` is not part of the optional theme and is also present when `meak-theme` is not used. See
[Runtime and dependencies](../runtime-and-dependencies.md#static-resources) for the general public-resource rules.

## Try the contact manager

In a checkout of the MEAK framework, run `./gradlew :meak-theme-example:run` and open
[the contact list](http://localhost:8080/app.html). Choose **Edit** to see a populated form. Choose **New contact**
and save an empty form to see validation. The example uses in-memory data. Restart it to reset the contacts.

[Compare desktop and mobile screenshots and download CSS examples](https://meak.dev/docs/guide/advanced/theme.html#theme-preview).

The refreshed default follows meak.dev. Its navy navigation, white wordmark and dark red buttons come from the
theme dependency. You can also open `/meak.html` on your local server to inspect the bundled default styles
in isolation. That static page has no controller and does not load application overrides.

## Navigation

Use `xt:navigation` for the standard theme navigation. It creates the logo, `<nav>`, and list structure used by
`meak.css`. Navigation supports two visible levels: top-level items and dropdown groups.

Original:

```html

<xt:navigation logo="/theme-logo.svg" logo-alt="Acme CRM">
    <xt:nav-item page="/dashboard.html" label="Dashboard"/>
    <xt:nav-group label="Customers">
        <xt:nav-item page="/customers.html" label="All customers"/>
        <xt:nav-item page="/pipeline.html" label="Pipeline"/>
    </xt:nav-group>
    <xt:nav-item modal="HelpModal" label="Help"/>
</xt:navigation>
```

Generated:

```html

<nav class="nav">
    <div class="logo">
        <img src="/theme-logo.svg" alt="Acme CRM">
    </div>
    <ul>
        <li><a m:page="/dashboard.html">Dashboard</a></li>
        <li>
            <a href="#">Customers</a>
            <ul>
                <li><a m:page="/customers.html">All customers</a></li>
                <li><a m:page="/pipeline.html">Pipeline</a></li>
            </ul>
        </li>
        <li><a m:modal="HelpModal">Help</a></li>
    </ul>
</nav>
```

`xt:nav-item` supports `page`, `frontlet`, `modal`, and `href`. Use `xt:nav-group` for dropdowns.

Use `<xt:navigation logo="none">` to omit the image. For a custom logo, supply both `logo` and `logo-alt`.
The default logo has white lettering. Switch to a dark logo when using a light header.

## Standard Form Page

For a standard form page, write `xt:form-page`. It creates the wrapper, heading, form, fields, messages, and submit
button.

`xt:input`, `xt:textarea`, `xt:checkbox`, `xt:radio`, and `xt:select` require `title`. `binding` stays a
technical field name; `title` is the text shown to the user.

Original:

```html

<xt:form-page title="Edit customer"
              binding="customer"
              action="saveCustomer"
              submit-label="Save">
    <xt:input binding="firstName" title="First name"/>
    <xt:input binding="lastName" title="Last name"/>
    <xt:select binding="stage" title="Stage" options="stages"/>
    <xt:radio binding="preferredContact" title="Preferred contact" options="contactTypes"/>
    <xt:checkbox binding="newsletter" title="Newsletter"/>
    <xt:textarea binding="notes" title="Notes"/>
</xt:form-page>
```

Generated:

```html

<main class="wrapper">
    <h1>Edit customer</h1>
    <form m:binding="customer">
        <div class="form-field">
            <label for="firstName" m:binding="firstName" m:error-class="error">First name</label>
            <input id="firstName" type="text" m:binding="firstName" m:error-class="error">
            <div m:message-for="firstName"></div>
        </div>

        <div class="form-field">
            <label for="lastName" m:binding="lastName" m:error-class="error">Last name</label>
            <input id="lastName" type="text" m:binding="lastName" m:error-class="error">
            <div m:message-for="lastName"></div>
        </div>

        <div class="form-field">
            <label for="stage" m:binding="stage" m:error-class="error">Stage</label>
            <select id="stage" m:binding="stage" m:error-class="error">
                <option m:repeat="option:stages" value="${option}">${option}</option>
            </select>
            <div m:message-for="stage"></div>
        </div>

        <button type="submit" m:action="saveCustomer">Save</button>
    </form>
</main>
```

The controller stays ordinary MEAK code:

```java
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;
import java.util.List;

@Page("/customers.html")
class CustomersPage {

    @FormData("customer")
    Customer customer() {
        return new Customer();
    }

    @ModelData("stages")
    List<CustomerStage> stages() {
        return List.of(CustomerStage.values());
    }

    @ModelData("contactTypes")
    List<ContactType> contactTypes() {
        return List.of(ContactType.values());
    }

    @Action
    void saveCustomer(@FormData("customer") Customer customer) {
        // save
    }
}
```

## Form Fragments

`xt:form` is the smaller variant of `xt:form-page`. Use it when the page already has its own surrounding
structure and only the form itself should be generated. The field syntax is the same: `xt:input`, `xt:textarea`,
`xt:checkbox`, `xt:radio`, `xt:select`, field messages, and the submit action are handled exactly like in a
standard form page.

Original:

```html

<xt:form binding="customer" action="saveCustomer" submit-label="Save">
    <xt:input binding="firstName" title="First name"/>
    <xt:input binding="lastName" title="Last name"/>
</xt:form>
```

Generated:

```html

<form m:binding="customer">
    <div class="form-field">
        <label for="firstName" m:binding="firstName" m:error-class="error">First name</label>
        <input id="firstName" type="text" m:binding="firstName" m:error-class="error">
        <div m:message-for="firstName"></div>
    </div>

    <div class="form-field">
        <label for="lastName" m:binding="lastName" m:error-class="error">Last name</label>
        <input id="lastName" type="text" m:binding="lastName" m:error-class="error">
        <div m:message-for="lastName"></div>
    </div>

    <button type="submit" m:action="saveCustomer">Save</button>
</form>
```

## Input

Use `xt:input` for a complete field with label, input, error class hook, and message.

Original:

```html

<xt:input binding="email" title="E-mail address" type="email"/>
```

Generated:

```html

<div class="form-field">
    <label for="email" m:binding="email" m:error-class="error">E-mail address</label>
    <input id="email" type="email" m:binding="email" m:error-class="error">
    <div m:message-for="email"></div>
</div>
```

Normal input attributes are kept:

```html

<xt:input binding="amount" title="Amount" type="number" min="0" step="0.01" placeholder="0.00"/>
```

Use `span` when the generated field wrapper should span several grid columns. The attribute is applied to the generated
`div.form-field`, not to the input element.

Original:

```html

<xt:input binding="notes" title="Notes" span="2"/>
```

Generated:

```html

<div class="form-field span2">
    <label for="notes" m:binding="notes" m:error-class="error">Notes</label>
    <input id="notes" type="text" m:binding="notes" m:error-class="error">
    <div m:message-for="notes"></div>
</div>
```

## Select

Use `xt:select` for a complete select field. `options` names the `@ModelData` value used to create `<option>`
elements.

Original:

```html

<xt:select binding="stage" title="Stage" options="stages"/>
```

Generated:

```html

<div class="form-field">
    <label for="stage" m:binding="stage" m:error-class="error">Stage</label>
    <select id="stage" m:binding="stage" m:error-class="error">
        <option m:repeat="option:stages" value="${option}">${option}</option>
    </select>
    <div m:message-for="stage"></div>
</div>
```

`xt:select` also supports `span` with the same wrapper behavior as `xt:input`.

For option objects, use `option-value` and `option-label`.

Original:

```html

<xt:select binding="stage" title="Stage" options="stages" option-value="code" option-label="label"/>
```

Generated option:

```html

<option m:repeat="option:stages" value="${option.code}">${option.label}</option>
```

Use `option-var` when another variable name reads better:

```html

<xt:select binding="stage"
           title="Stage"
           options="stages"
           option-var="stage"
           option-value="code"
           option-label="label"/>
```

This becomes:

```html

<option m:repeat="stage:stages" value="${stage.code}">${stage.label}</option>
```

## Textarea, Checkbox, And Radio

Use `xt:textarea` for longer text values. It creates the label, textarea, error class hook, and message in the same
way as `xt:input`.

Original:

```html

<xt:textarea binding="notes" title="Notes" rows="5" span="2"/>
```

Generated:

```html

<div class="form-field span2">
    <label for="notes" m:binding="notes" m:error-class="error">Notes</label>
    <textarea id="notes" rows="5" m:binding="notes" m:error-class="error"></textarea>
    <div m:message-for="notes"></div>
</div>
```

Use `xt:checkbox` for boolean values:

```html

<xt:checkbox binding="newsletter" title="Newsletter"/>
```

Radio groups are intentionally closer to `xt:select` than to raw `<input type="radio">`. The options come from
`@ModelData`, and labels are generated by the theme.

Original:

```html

<xt:radio binding="preferredContact"
          title="Preferred contact"
          options="contactTypes"
          option-value="code"
          option-label="label"/>
```

Generated choice:

```html
<label m:repeat="option:contactTypes">
    <input type="radio" m:binding="preferredContact" value="${option.code}">
    <span>${option.label}</span>
</label>
```

`xt:radio` also supports `option-var`, `option-value`, and `option-label` with the same meaning as `xt:select`.

## Grid

Use `xt:grid` when you only want to say how many columns the theme should use.
`columns="3"` generates the CSS class `col3`. In the default theme, `col3` means a CSS grid with three equal columns.
Likewise, `columns="2"` generates `col2`, `columns="4"` generates `col4`, and so on up to `col11`.

Original:

```html

<xt:grid columns="3">
    <xt:input binding="firstName" title="First name"/>
    <xt:input binding="lastName" title="Last name"/>
    <xt:select binding="stage" title="Stage" options="stages" span="3"/>
</xt:grid>
```

Generated:

```html

<section class="col3">
    <div class="form-field">
        ...
    </div>
    <div class="form-field">
        ...
    </div>
    <div class="form-field span3">
        ...
    </div>
</section>
```

`span="3"` on a field generates `span3` on the field wrapper. In a `col3` grid, that field uses the full row.

`columns` accepts `2` through `11`. The generated element is a `<section>` by default. Use `as` for another element:

```html

<xt:grid as="div" columns="2">
    ...
</xt:grid>
```

The default grid collapses to one column at 700 CSS pixels and below, including fields with a span.
Use spans from 1 to 11 and keep them within the number of columns in the parent grid.

For a wide table, wrap it in `<div class="table-scroll" tabindex="0" role="region" aria-label="Contacts">`.
This keeps horizontal scrolling inside the table area. For short records, add `class="stack"` to the table and
`data-label` to cells. At phone widths each row becomes a vertical list with its actions below the values.

```html
<table class="stack">
    <thead><tr><th>Name</th><th>Email</th></tr></thead>
    <tbody>
        <tr m:repeat="contact:${contacts}">
            <td>${contact.name}</td>
            <td data-label="Email">${contact.email}</td>
        </tr>
    </tbody>
</table>
```

## Validation

The validator treats `xt:form-page`, `xt:form`, `xt:input`, `xt:textarea`, `xt:checkbox`,
`xt:radio`, and `xt:select` as theme syntax, not as generated markup. The extension is loaded from `meak-theme`,
so validation errors point to the `xt:*` line written by the user.

Form field bindings are checked against the `@FormData` object. Theme field tags must have `title`, and the `options`
value of `xt:select` and `xt:radio` is checked as model data usage.

Theme tags and normal MEAK markup can be mixed when that makes a page clearer:

```html

<form m:binding="customer">
    <input m:binding="id" type="hidden">
    <xt:input binding="firstName" title="First name"/>
    <xt:input binding="lastName" title="Last name"/>
</form>
```

## Customize The Theme

Create `src/main/resources/public/theme.css` in your application when you want to change the basic appearance.

```css
:root {
  --nav-bg: #103c3b;
  --nav-highlight: #98e3cf;
  --accent: #006858;
  --text: #111827;
  --bg: #ffffff;
  --bg-secondary: #f3f4f6;
  --radius: 6px;
}
```

`theme.css` is loaded after the theme CSS, so it can override the variables. Keep this file small. It is intended for
customizing the default theme, not for replacing it.

Useful variables:

| Variable         | Purpose                                                                     |
|------------------|-----------------------------------------------------------------------------|
| `--accent`, `--on-accent` | Button background and foreground. The accent also marks links and focus. |
| `--nav-bg`, `--nav-text`, `--nav-highlight` | Header background, links and underline |
| `--surface` | Controls, panels and dialogs |
| `--error`, `--success`, `--warning` | Feedback colors |
| `--ctrl-h`, `--content-width` | Control height and maximum wrapper width |
| `--text`         | Main text color                                                             |
| `--muted`        | Secondary text color                                                        |
| `--bg`           | Main background color                                                       |
| `--bg-secondary` | Secondary background color for tables and panels                            |
| `--border`       | General border color                                                        |
| `--field-border` | Input, select, textarea, and fieldset border color                          |
| `--radius`       | Border radius for inputs, buttons, and panels                               |
| `--base-font`    | Base page font size                                                         |
| `--form-font`    | Form/control font size                                                      |
| `--grid-gap`     | Gap between grid columns                                                    |

Add your own logo here:

```text
src/main/resources/public/theme-logo.svg
```

Use it from `xt:navigation`:

```html

<xt:navigation logo="/theme-logo.svg" logo-alt="Acme CRM">
    ...
</xt:navigation>
```

The default navigation logo is the MEAK wordmark at `/default-theme-logo.svg`. The default page shell uses the MEAK symbol at `/default-theme-icon.svg` as its favicon.

## Replace the entire theme

Keep the `meak-theme` dependency for the `xt:*` transformer. Create
`src/main/resources/public/meak-theme-replacement.css` and restart the application.
MEAK omits the automatic links for `default-theme.css` and `meak.css`. It loads `default-main.css` for runtime
elements, then your replacement, other application CSS and finally `theme.css` if present.
Remove any manual links to the old styles from your own page shell.

Start with the [standalone contact example](https://meak.dev/public/theme/meak-theme-replacement.css).
Style the generated HTML, including `.nav`, `.wrapper`, the grid and span classes you use, `.form-field`,
`.choice-row`, `.error` and the controls. The replacement supplies its own responsive layout and colors.
The logo and favicon are separate resources. Use the navigation attributes above and an application
`src/main/resources/index.html` with your own icon link if needed.

Check the stylesheet links in the browser after restarting. To restore the defaults, move the replacement
outside `public` and restart. Renaming it to another CSS filename inside `public` would still load its rules.

## Manual HTML And Classes

The generated theme tags cover standard pages. When the page needs a different structure, write normal HTML and use the
same CSS classes directly.

Manual navigation:

```html

<nav class="nav">
    <div class="logo">
        <img src="/theme-logo.svg" alt="Logo">
    </div>
    <ul>
        <li><a m:page="/dashboard.html">Dashboard</a></li>
        <li>
            <a href="#">Contacts</a>
            <ul>
                <li><a m:page="/contacts.html">All contacts</a></li>
                <li><a m:page="/contacts/new.html">New contact</a></li>
            </ul>
        </li>
    </ul>
</nav>
```

Manual grid:

```html

<main class="wrapper">
    <section class="col3">
        <div>First</div>
        <div>Second</div>
        <div>Third</div>
    </section>
</main>
```

Use `span1` through `span11` when an item should span several columns:

```html

<section class="col4">
    <div class="span2">Wide area</div>
    <div>Small area</div>
    <div>Small area</div>
</section>
```

Manual form:

```html

<form m:binding="contact">
    <div class="col2">
        <div class="form-field">
            <label for="firstName" m:binding="firstName" m:error-class="error">First name</label>
            <input id="firstName" type="text" m:binding="firstName" m:error-class="error">
            <div m:message-for="firstName"></div>
        </div>

        <div class="form-field">
            <label for="lastName" m:binding="lastName" m:error-class="error">Last name</label>
            <input id="lastName" type="text" m:binding="lastName" m:error-class="error">
            <div m:message-for="lastName"></div>
        </div>

        <div class="span2">
            <button m:action="save" type="submit">Save</button>
        </div>
    </div>
</form>
```

Use `button-secondary` for a secondary button style:

```html

<button class="button-secondary" m:action="cancel" type="button">Cancel</button>
```

The theme also includes simple panel and message classes:

```html

<div class="message">Saved successfully.</div>
<div class="warning">Check the entered values.</div>
<div class="tipp">Use the search field to narrow the list.</div>
```

MEAK validation global messages render with the `error` class on their generated list and list items, so the theme or
your `theme.css` can style them.
