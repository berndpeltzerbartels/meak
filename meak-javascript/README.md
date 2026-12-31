# MEAK JavaScript Runtime

This module contains the browser-side runtime of MEAK.

Most end users do not depend on it directly. It is brought in through the selected MEAK runtime such as `meak-boot` or
`meak-spring`.

## What It Does

The JavaScript runtime is responsible for:

- SPA-style navigation without full page reloads
- invoking MEAK actions and loading model data
- updating pages and frontlets in the browser
- reacting to server-triggered refresh events

## Refresh Events

MEAK uses refresh events as lightweight notifications from server to browser.

Important design rule:

- refresh events only carry event keys
- they do not carry application data payloads

When the browser receives such an event, it reloads the affected page or frontlet data through the regular MEAK HTTP
flow.

This means the push channel stays simple and does not become a second API layer.

## Transport

The preferred transport for refresh notifications is Server-Sent Events (SSE).

The browser subscribes to:

- `/meak/events`

The client identifier is sent as a query parameter because native browser `EventSource` connections do not allow custom
request headers.

## Adding Custom JavaScript

Custom JavaScript is bundled into the generated MEAK browser runtime.

The main supported mechanism is classpath-based registration through:

- `META-INF/meak/js/extensions`

This file contains one classpath resource path per line. Each listed JavaScript file is loaded and appended to the
generated browser bundle.

Example:

`META-INF/meak/js/extensions`

```text
js/my-extension.js
js/my-el-functions.js
```

If those files are available on the classpath, they are bundled into `/bundle.min.js`.

### Recommended Variant

At the moment, the classpath-list mechanism is the reliable and recommended way to add custom JavaScript.

[JavascriptExtensionLoader](src/main/java/dev/meak/js/JavascriptExtensionLoader.java) loads the extensions.

If you want a predictable result today, prefer `META-INF/meak/js/extensions`.

## Extending The EL

There is a special case for extending the MEAK expression language (EL).

The browser runtime provides a small public MEAK API for registering custom functions:

```javascript
MEAK.addElFunction("formatCurrency", function(value, currency, locale) {
    const number = Number(value);
    if (Number.isNaN(number)) {
        return "";
    }
    return new Intl.NumberFormat(locale || undefined, {
        style: "currency",
        currency: currency || "EUR"
    }).format(number);
});
```

This is useful when you want to call project-specific presentation helpers from MEAK expressions in templates.

Then in HTML:

```html
<span>${formatCurrency(order.total, "EUR", "de-DE")}</span>
```

Relevant implementation files:

- `src/main/js/classes/parse/ELFunctions.js`
- `src/main/js/classes/parse/AstGenerator.js`

## Notes About Scope

- Custom JavaScript added this way becomes part of the global browser bundle.
- It is loaded eagerly, not on demand.
- Refresh events should stay notification-only. Do not use custom JavaScript to turn the refresh channel into a second
  business API unless that is a deliberate architectural decision.

## Notes For Contributors

- Keep transport logic lightweight. Refresh events are notifications, not data messages.
- If you change application startup or refresh behavior, review both:
  - `src/main/js/app`
  - `src/main/js/test`
- Integration-test helper names should describe behavior, not protocol details.
