# Custom JavaScript

[Documentation map](../../../README.md)

MEAK applications are single-page applications. Do not rely on `<script>` tags inside page or frontlet templates:
browsers do not execute script tags that are inserted into the DOM later as part of a page/frontlet update.

Use a JavaScript extension when project code needs browser-side behavior that is not covered by normal MEAK templates.

Treat extension scripts as trusted application code. Keep untrusted values in data, use `textContent` for text and validate URL destinations before binding them. Never turn user input into script source, inline event handlers or HTML. Keep secrets and permission checks on the server.

Integration tests do not run this JavaScript in a real browser. They use GraalVM JavaScript plus MEAK' small Java
implementation of common browser objects. This is good for fast tests of MEAK DOM behavior, custom EL functions, and
simple DOM manipulation, but it is not a full Web Platform implementation. See
[Integration-test browser model](integration-test-browser.md) for the supported objects and the known limits.

Write extension files as strict, browser-compatible plain JavaScript. MEAK bundles extension files into the generated
browser runtime; they are not loaded as JavaScript modules. Do not use `export` / `import` syntax in these files.

MEAK exposes only a small public browser API as `window.MEAK`. The internal application runtime is intentionally not
published as `window.app`, so separate static scripts cannot mutate framework internals by accident. JavaScript
extension
files can use this API while the bundle is loaded, for example to register expression-language functions.

## Register Extension Files

Create this file:

```text
src/main/resources/META-INF/meak/js/extensions
```

List one JavaScript resource path per line:

```text
js/app-functions.js
js/analytics.js
```

Put the referenced files under `src/main/resources`:

```text
src/main/resources/js/app-functions.js
src/main/resources/js/analytics.js
```

MEAK reads every `META-INF/meak/js/extensions` file on the classpath, loads the listed JavaScript files, and bundles them
with the MEAK browser runtime. This also works from dependency JARs.

## Add A JavaScript Extension Dependency

Some browser libraries can be added as ordinary dependencies. For example, MEAK provides a small jQuery extension
artifact:

```groovy
dependencies {
    implementation "dev.meak:meak-javascript-jquery:0.6.0"
}
```

That artifact depends on the jQuery WebJar and registers the minified jQuery file as a MEAK JavaScript extension. The
application does not need to copy `jquery.min.js` into its own resources.

Use this style when a library should be shared by several applications or when you want a dependency to bring its own
browser integration. The JavaScript is still bundled into the MEAK browser runtime; it is not loaded from a CDN.

## Add Custom EL Functions

Custom expression-language functions are JavaScript functions registered in the browser runtime.

`src/main/resources/js/app-functions.js`

```javascript
MEAK.addElFunction('formatCurrency', function(value, currency, locale) {
    const number = Number(value);
    if (Number.isNaN(number)) {
        return '';
    }
    return new Intl.NumberFormat(locale || undefined, {
        style: 'currency',
        currency: currency || 'EUR'
    }).format(number);
});
```

Register that file:

```text
# src/main/resources/META-INF/meak/js/extensions
js/app-functions.js
```

Use the function in a template:

```html
<span>${formatCurrency(order.total, 'EUR', 'de-DE')}</span>
```

Function arguments can be expressions, just like built-in EL functions:

```html
<span>${formatCurrency(sum(order.lines), customer.currency, customer.locale)}</span>
```

Custom functions run in the browser. Use them for presentation helpers such as formatting, labels, or small display
decisions. Keep validation, permissions, persistence, and business decisions in Java.

## Publish Your Own JavaScript Extension Artifact

MEAK searches the whole classpath for JavaScript extension registries. That makes it easy to create your own artifact
that adds JavaScript to every application that depends on it. A reusable JavaScript extension artifact is just a JAR
with
normal resources. The artifact can contain application code, a company-specific helper library, or a small wrapper
around
a browser library. It can also be a reusable EL function library for templates used across several applications.

For example, a company could publish an internal browser-behavior artifact:

```groovy
plugins {
    id "java-library"
}

group = "com.example"
version = "1.0.0"
```

Add the extension registry:

```text
src/main/resources/META-INF/meak/js/extensions
```

List the classpath resource that should be bundled:

```text
company/browser/company-ui.js
company/browser/usage-tracking.js
```

Put the referenced files into the same artifact:

```text
src/main/resources/company/browser/company-ui.js
src/main/resources/company/browser/usage-tracking.js
```

When an application adds this artifact as a dependency, `JavascriptExtensionLoader` finds the registry file, reads the
listed JavaScript resources, and appends them to the MEAK browser runtime.

Use the artifact from an application like any other dependency:

```groovy
dependencies {
    implementation "com.example:company-browser-extensions:1.0.0"
}
```

The artifact must be available through the application's normal dependency resolution: for example from an internal
Maven repository such as Artifactory or Nexus, from another configured Maven repository, or from the local Maven
repository after running `publishToMavenLocal`.

## Global Browser Behavior

JavaScript extensions can also add application-wide browser behavior:

```javascript
document.addEventListener('click', event => {
    const target = event.target.closest('[data-track]');
    if (!target) {
        return;
    }
    console.debug('tracked click', target.dataset.track);
});
```

Keep this kind of code small and defensive. MEAK will load it for the application, not for a single page only.

## Submit A MEAK Form From JavaScript

Most forms should be submitted by a normal MEAK submit button:

```html

<button type="submit" m:action="save">Save</button>
```

For browser interactions that are not naturally a button click, for example drag and drop, a JavaScript extension can
submit an existing MEAK form by its ordinary HTML `id`:

```html
<form id="moveForm" m:binding="move">
    <input type="hidden" m:binding="from" id="fromField">
    <input type="hidden" m:binding="to" id="toField">
</form>
```

```javascript
function submitMove(from, to) {
    document.getElementById('fromField').value = from;
    document.getElementById('toField').value = to;
    MEAK.submitForm('moveForm', 'doMove');
}
```

The second argument is the `@Action` name. MEAK still performs normal form binding, validation, and action response
handling; the JavaScript only decides when to submit.

## CSS And Static Assets

CSS does not have the same execution problem as JavaScript. Put public files in:

```text
src/main/resources/public/
```

Reference them from templates without the `public` segment:

```html

<link rel="stylesheet" href="/css/app.css">
<img src="/images/logo.png" alt="Logo">
```

CSS and JavaScript files under classpath `public` resources are also added to the root page automatically. Use
`META-INF/meak/js/extensions` instead when JavaScript should become part of the MEAK browser runtime bundle. See
[Runtime and dependencies](../runtime-and-dependencies.md#static-resources).

If you use `meak-theme`, prefer `public/theme.css` for small variable overrides. See [MEAK theme](theme.md).

## When To Use This

Use custom JavaScript for small browser-side extension points, custom EL functions, third-party browser libraries, or
application-wide instrumentation.

Do not use it to reimplement MEAK navigation, form binding, validation, or frontlet updates. Those are framework
features and should stay in Java controllers and MEAK templates.
