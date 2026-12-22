# Forms and Validation

[Documentation map](../../README.md)

MEAK binds form data to Java objects with `@FormData`. Actions receive typed form objects instead of manually parsing
request parameters.

## Basic Form Binding

To save and keep working on this page, use a `void` action. Here the form provider creates a blank form
for the next user after a successful save. For an edit screen, read the saved record in that provider instead.
See [save and stay](howtos.md#save-and-stay-on-the-same-page).

```java
package example.users;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;

@Page("/users/new.html")
class NewUserPage {
    private final UserService userService;

    NewUserPage(UserService userService) {
        this.userService = userService;
    }


    @FormData("user")
    User user() {
        return new User("", "");
    }

    @Action
    void saveUser(@FormData("user") User user) {
        userService.save(user);
    }

    record User(String firstName, String email) {
    }
}
```

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head>
    <meta charset="UTF-8">
    <title>New User</title>
</head>
<body>
    <form m:binding="user">
        <label>
            First name
            <input type="text" m:binding="firstName"/>
        </label>

        <label>
            Email
            <input type="email" m:binding="email"/>
        </label>

        <button type="submit" m:action="saveUser">Save</button>
    </form>
</body>
</html>
```

The form binding name and `@FormData` name must match. Use the name alone, for example `m:binding="customer"`.
Pass action inputs with `<m:parameter>` on the submit button. Pass frontlet parameters on the element that opens the frontlet.
<!-- since:0.5.1 -->
A query string in the form binding is invalid.
<!-- end-since -->

`@FormData` methods can use the same lifecycle `load` attribute as `@ModelData`. This only affects methods that
initialize a form, not action parameters that receive submitted form data. `@FormData` on a parameter is only valid on
an `@Action` method, because submitted form values exist only while that action is processed. A `@FormData` method must
return a form object; returning `null` is rejected.

```java
import dev.meak.FormData;
import dev.meak.ModelDataLoad;

@FormData(value = "user", load = ModelDataLoad.INITIAL)
User emptyUser() {
    return new User("", "");
}

@FormData(value = "user", load = ModelDataLoad.AFTER_ACTION)
User userAfterSave() {
    return new User("Saved", "");
}
```

An action may return form data directly when the action is meant to select or replace the currently edited object.
`@Action` acts as a lifecycle filter here: the method is not a form initializer and is not called by the normal form
model request. It runs only when the matching action is triggered, and then its return value becomes the form data for
the next render.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.FormData;

@Action
@FormData("user")
User selectUser(@ActionParameter("userId") long userId) {
    return userService.findById(userId);
}
```

## Multiple Submit Actions

One form can have multiple actions. A button or link sends the enclosing MEAK form. If the action requires `@FormData("decision")`, keep its trigger inside `<m:form binding="decision">` or `<form m:binding="decision">`. A nearby form is not submitted. In a repeated table, put the table inside the form or place a separate form inside each cell that needs one. See [missing form data](troubleshooting.md#no-form-data-found-for-key-key).

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.FormData;

@Action("saveDraft")
void saveDraft(@FormData("document") Document document,
               @ActionParameter("mode") String mode) {
    documentService.saveDraft(document);
}

@Action("publish")
Class<?> publish(@FormData("document") Document document,
                 @ActionParameter("mode") String mode) {
    documentService.publish(document);
    return PublishedDocumentsPage.class;
}
```

```html
<form m:binding="document">
    <input type="text" m:binding="title"/>
    <textarea m:binding="content"></textarea>

    <button type="submit" m:action="saveDraft">
        <m:parameter name="mode" value="draft"/>
        Save draft
    </button>
    <button type="submit" m:action="publish">
        <m:parameter name="mode" value="publish"/>
        Publish
    </button>
</form>
```

Element syntax:

```html
<m:form binding="document">
    <m:input type="text" binding="title"/>
    <m:textarea binding="content"/>

    <m:submit action="saveDraft">
        <m:parameter name="mode" value="draft"/>
        Save draft
    </m:submit>
    <m:submit action="publish">
        <m:parameter name="mode" value="publish"/>
        Publish
    </m:submit>
</m:form>
```

Form submit actions support the same child `<m:parameter>` syntax as action links and action buttons. The submitted
form object is read with `@FormData`; submitter-specific values are read with `@ActionParameter`.

## Nested Objects and Lists

Use dot notation for nested objects:

```html
<input type="text" m:binding="customer.name"/>
<input type="email" m:binding="customer.email"/>
<input type="text" m:binding="shippingAddress.street"/>
```

Use indexed notation for lists:

```html
<div m:foreach="item:${cart.items}">
    <input type="hidden" m:binding="items[${itemIndex}].productId"/>
    <input type="number" m:binding="items[${itemIndex}].quantity"/>
</div>
```

Use repeated bindings when several controls should contribute values to the same Java property. This is common for
checkbox groups:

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

```html
<form m:binding="product">
    <input type="checkbox" m:binding="tags" value="new"/>
    <input type="checkbox" m:binding="tags" value="sale"/>
    <input type="checkbox" m:binding="tags" value="archived"/>

    <button type="submit" m:action="save">Save</button>
</form>
```

Element syntax:

```html
<m:form binding="product">
    <m:checkbox binding="tags" value="new"/>
    <m:checkbox binding="tags" value="sale"/>
    <m:checkbox binding="tags" value="archived"/>

    <m:submit action="save">Save</m:submit>
</m:form>
```

If the user selects `new` and `sale`, the action receives both values in `Product.tags`.

## File Uploads

Use a normal file input in the form and mark the matching form field with `@Upload`. MEAK switches the submitted request
to `multipart/form-data`, binds the uploaded file to the form object, and runs upload size checks before the action
method is called.

```java
package example.documents;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.Upload;
import dev.meak.UploadedFile;

@Page("/documents/new.html")
class NewDocumentPage {
    private final DocumentService documentService;

    NewDocumentPage(DocumentService documentService) {
        this.documentService = documentService;
    }


    @FormData("document")
    Document document() {
        return new Document();
    }

    @Action
    void save(@FormData("document") Document document) {
        documentService.store(document.title, document.attachment);
    }

    static class Document {
        public String title;

        @Upload(maxSize = 5 * 1024 * 1024)
        public UploadedFile attachment;
    }
}
```

```html
<form m:binding="document">
    <input type="text" m:binding="title"/>
    <input type="file" m:binding="attachment"/>
    <span m:message-for="attachment"></span>
    <button type="submit" m:action="save">Save</button>
</form>
```

Element syntax:

```html
<m:form binding="document">
    <m:input type="text" binding="title"/>
    <m:input type="file" binding="attachment"/>
    <m:message message-for="attachment"/>
    <m:submit action="save">Save</m:submit>
</m:form>
```

`@Upload` supports `UploadedFile`, `List<UploadedFile>`, `byte[]`, and `String`. `String` uploads are decoded as UTF-8.
Use `List<UploadedFile>` when the input allows several selected files.

Upload limits deliberately have two layers:

- `UploadConfiguration.getMaxRequestSize()` is the early HTTP limit for the complete multipart request. It protects the
  runtime before controller validation starts. When this limit is exceeded, the request can be rejected with HTTP 413.
- `UploadConfiguration.getMaxFileSize()` is the default validation limit for one uploaded file.
- `@Upload(maxSize = ...)` overrides the per-file validation limit for one field or controller parameter.

For user-friendly validation messages, configure the request limit high enough for the largest form submission that
should still reach validation. Keep it finite: it is still the transport-level protection against oversized requests.

```java
import dev.meak.UploadConfiguration;
import dev.meak.context.Component;

@Component
class DocumentUploadConfiguration implements UploadConfiguration {

    @Override
    public long getMaxFileSize() {
        return 2 * 1024 * 1024;
    }

    @Override
    public long getMaxRequestSize() {
        return 20 * 1024 * 1024;
    }
}
```

## Type Conversion

MEAK deserializes submitted form values into the Java types used by the `@FormData` object. Empty strings are treated as
missing values; with `@Mandatory`, that becomes a validation error.

Numbers are parsed in two steps. MEAK first accepts the canonical Java/JSON representation, then falls back to the
request locale. That means a German user can enter `1.234,56` for `BigDecimal`, `Double`, or `Float`, while `1234.56`
still works as a canonical value. Integer types also accept locale grouping, such as `1.234` in German or `1,234` in
English, but reject fractional values like `1,5`.

```java
import java.math.BigDecimal;

record Product(String name,
        BigDecimal price,
        Integer stock) {
}
```

```html
<form m:binding="product">
    <input type="text" m:binding="name"/>
    <input type="text" m:binding="price"/>
    <input type="text" m:binding="stock"/>
    <button type="submit" m:action="save">Save</button>
</form>
```

Element syntax:

```html
<m:form binding="product">
    <m:input type="text" binding="name"/>
    <m:input type="text" binding="price"/>
    <m:input type="text" binding="stock"/>
    <m:submit action="save">Save</m:submit>
</m:form>
```

### Custom formatters

Use a formatter when the displayed string is application-specific, for example money with a currency symbol,
percentages, coordinates, or a date format that differs from the built-in conversion.

```java
import dev.meak.Formatter;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.time.ZoneId;
import java.util.Locale;

class MoneyFormatter implements Formatter<BigDecimal> {

    @Override
    public String format(BigDecimal value, Locale locale, ZoneId zoneId) {
        return NumberFormat.getCurrencyInstance(locale).format(value);
    }

    @Override
    public BigDecimal parse(String text, Locale locale, ZoneId zoneId) {
        var format = NumberFormat.getCurrencyInstance(locale);
        if (format instanceof DecimalFormat decimalFormat) {
            decimalFormat.setParseBigDecimal(true);
        }
        var position = new ParsePosition(0);
        var number = format.parse(text, position);
        if (number == null || position.getIndex() != text.length()) {
            throw new IllegalArgumentException("Invalid money value");
        }
        if (number instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        return BigDecimal.valueOf(number.doubleValue());
    }
}
```

```java
import dev.meak.UseFormatter;

import java.math.BigDecimal;

record Product(@UseFormatter(MoneyFormatter.class) BigDecimal price) {
}
```

## Validation

MEAK validates submitted form data before the action method executes. If validation fails, the action is not called and
validation messages are available to the template.

Bind the application object directly when its fields match the editable values. Java classes and records both work. On records, put validation annotations directly on the record components; MEAK
reads those component annotations during deserialization and validation.

```java
package example.users;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.validation.EMail;
import dev.meak.validation.LabelKey;
import dev.meak.validation.Mandatory;
import dev.meak.validation.MinLength;

@Page("/register.html")
class RegisterPage {
    private final UserService userService;

    RegisterPage(UserService userService) {
        this.userService = userService;
    }


    @FormData("user")
    User user() {
        return new User("", "");
    }

    @Action
    void register(@FormData("user") User user) {
        userService.register(user);
    }

    record User(@Mandatory
            @LabelKey("user.email")
            @EMail
            String email,

            @Mandatory
            @LabelKey("user.password")
            @MinLength(8)
            String password) {
    }
}
```

```html
<form m:binding="user">
    <m:global-messages/>

    <label>
        Email
        <input type="email" m:binding="email"/>
    </label>
    <div m:message-for="email"></div>

    <label>
        Password
        <input type="password" m:binding="password"/>
    </label>
    <div m:message-for="password"></div>

    <button type="submit" m:action="register">Register</button>
</form>
```

Common annotations:

| Annotation | Purpose |
| --- | --- |
| `@Mandatory` | Rejects missing, empty and whitespace-only strings (`String.isBlank()`). Surrounding whitespace in a nonblank value is preserved. |
| `@EMail` | String must be an email address. |
| `@MinLength` | String, collection, array, or map must have a minimum length or size. |
| `@RegExpr` | String must match a regular expression. |
| `@LabelKey` | Supplies a context-specific label for validation messages. |

Field messages are shown with `m:message-for`. Global validation messages are shown with
`<m:global-messages/>`.

Validation annotations can live on a single field or on the form object itself. Field validation is for one value, such
as `email` or `password`. Object validation is for rules that need the complete form, such as "end date must be after
start date" or "discount must not exceed subtotal".

```html
<form m:binding="user">
    <div m:message-for="email"></div>
    <m:global-messages/>
</form>
```

`<m:global-messages/>` belongs to the form validation result. Use it for validation messages that are not attached to
one field, for example a cross-field rule or a custom validator that reports a form-level problem. It is not the general
application error area.

When global messages exist, MEAK renders this structure inside the `<m:global-messages/>` element:

```html
<ul class="error">
    <li class="error">Message text</li>
</ul>
```

Style the wrapper element, the generated list, or the shared `error` class in your CSS:

```css
.error {
    color: #b00020;
}

m\:global-messages ul.error {
    margin: 0;
    padding-left: 1.25rem;
}
```

Element syntax for field messages:

```html
<m:form binding="user">
    <m:global-messages/>
    <m:input binding="email"/>
    <m:message message-for="email"/>
</m:form>
```

The same field message can be written as an attribute or as a MEAK element. These two snippets are equivalent:

```html
<div m:message-for="email"></div>
```

```html
<m:message message-for="email"/>
```

Fields, labels, and wrappers can also get visual error state directly. Use `m:error-class` when MEAK should add a CSS
class while a validation message exists for the bound field:

```html
<input id="email" m:binding="email" m:error-class="error"/>
<label for="email" m:binding="email" m:error-class="error">Email</label>
```

If the element is not a form control and should only point at a field, use `m:error-binding`. This is useful for labels
or layout wrappers:

```html
<label for="email"
       m:error-binding="email"
       m:error-style="color: red; font-weight: bold">
    Email
</label>
```

`m:error-style` applies inline CSS for the error state. Prefer `m:error-class` for reusable application styling;
`m:error-style` is mainly useful for small prototypes or generated markup.

### Form errors, system messages and toasts

A **global validation message** belongs to the submitted form. Place `<m:global-messages/>` inside that form,
including in a frontlet or modal. A validator can supply both a short field message such as “Required” and
a sentence for the summary such as “First name is required”. Both help the user correct the input.

**System messages** can appear without a form, for example when loading a page fails because the server is
unreachable. The default browser shell provides `#system-messages` outside the page content. Keep it available
during navigation. Style it separately from the form summary. Do not duplicate it inside a page or frontlet.
A system error can remain visible until the next request clears it, even if CSS positions it like a toast.

**Toasts** are temporary notifications. Explicit action toasts and server error toasts use the browser's
`.meak-toast` elements and disappear after five seconds. Without a system message container, the browser
can also report a connection error as a toast.

Validation stays with the submitted form. Keep the system area visible for technical errors. If the submitted form has no global message tag,
it shows the summary in one temporary toast instead.

## Translate validation messages

Validation messages are resolved from message property files on the classpath. Application files override the MEAK
defaults. The same resolved bundle is also available in templates as `messages`, so ordinary UI text can use
`${messages.title}` or `${messages['customer.form.title']}`.

```properties
# messages.properties
validation.email=Please enter a valid email address
validation.mandatory=${label} is required
validation.sku=SKU must look like ABC-1234

user.email=Email
user.password=Password
```

Locale-specific files use the Java language suffix, for example `messages_de.properties`, `messages_fr.properties`,
`messages_es.properties`, or `messages_pl.properties`. MEAK ships default messages for English, German, French, Spanish,
and Polish.

For a request locale such as Polish, messages are resolved in this order:

1. `messages_pl.properties`
2. `default-messages_pl.properties`
3. `messages.properties`
4. `default-messages.properties`

The first matching key wins. Application files are the normal place for user-facing text. Default files are framework
fallbacks. Message templates can use `${label}` and validator-specific parameters such as `${minLength}`.

Use `@LabelKey` to reuse MEAK’s `@MinLength` validator for several fields while naming the right field in each error.

```java
import dev.meak.validation.LabelKey;
import dev.meak.validation.MinLength;

record Address(
        @MinLength(2) @LabelKey("address.city") String city,
        @MinLength(4) @LabelKey("address.street") String street) {
}
```

```properties
validation.minLength=${label} must contain at least ${minLength} characters
address.city=City
address.street=Street
```

For `street = "Oak"` the message is “Street must contain at least 4 characters”.
If no `@LabelKey` is present, MEAK uses the Java field, parameter, or record component name as the label key.

For `@Mandatory @LabelKey("order.customerName") String customerName`, add the label to
`src/main/resources/messages_de.properties` for German. The built-in validation texts can stay unchanged.

```properties
order.customerName=Kundenname
```

With the default German messages, the field shows “erforderlich” and the global message says “Kundenname ist erforderlich”.
Override `validation.mandatory` for the inline message or `validation.mandatory.global` for the global message.
These keys affect other required fields too. To translate the visible HTML label with the same key, use
`<label for="customerName">${messages['order.customerName']}</label>` and provide a translation for each supported locale.

## Limit the length of a note

<!-- since:0.3.0 -->
Since MEAK 0.3.0, use `@MaxLength` from `dev.meak.validation` on fields, record components or parameters. The limit is inclusive. It counts UTF-16 code units for strings, elements for collections and arrays (including primitive arrays), and entries for maps. Apply `@Mandatory` separately to require a value.

```java
import dev.meak.validation.MaxLength;
import java.util.List;

public record Note(@MaxLength(1000) String note, @MaxLength(5) List<String> tags,
                       @MaxLength(3) int[] ratings) {}
```

The localized error uses `validation.maxLength` with the placeholder `${maxLength}`.

<!-- end-since -->
Set `maxlength="1000"` on the bound textarea for immediate browser feedback. Check the capacity and character counting rules of the database column as well. If the schema already exists, add a new migration. Editing a previously applied creation step leaves existing databases unchanged.

## Custom Validators

Create a custom annotation with `@Validate`. Use a field annotation when the validator only needs one value.

```java
package example.validation;

import dev.meak.validation.Validate;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.RECORD_COMPONENT;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Retention(RUNTIME)
@Target({FIELD, PARAMETER, RECORD_COMPONENT})
@Validate(validatorClass = SkuValidator.class, messageKey = "validation.sku")
@interface Sku {
}
```

```java
package example.validation;

import dev.meak.UserContext;
import dev.meak.validation.Validator;
import dev.meak.validation.ValidatorException;
import dev.meak.context.Component;

import java.lang.reflect.AnnotatedElement;

@Component
class SkuValidator implements Validator<String> {

    private final ProductCatalog catalog;

    SkuValidator(ProductCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public void validate(String value, AnnotatedElement target, UserContext userContext) throws ValidatorException {
        if (value == null || !value.matches("[A-Z]{3}-[0-9]{4}")) {
            throw new ValidatorException();
        }
        if (!catalog.exists(value)) {
            throw new ValidatorException();
        }
    }
}
```

Custom validation is annotation-based: the form field, record component, or parameter receives your annotation, and the
annotation points to the validator through `@Validate`. Validators can be normal MEAK components, so constructor-injected
services or repositories are available for checks that need application state, such as a database lookup.

```java
record Product(@Sku String sku) {
}
```

For cross-field rules, put the validation annotation on the form class or record. The validator receives the complete
object.

```java
package example.validation;

import dev.meak.validation.Validate;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Retention(RUNTIME)
@Target(TYPE)
@Validate(
        validatorClass = DiscountValidator.class,
        messageKey = "validation.discount",
        globalMessageKey = "validation.discount.global"
)
@interface ValidDiscount {
}
```

```java
package example.orders;

import example.validation.ValidDiscount;

@ValidDiscount
record Discount(int subtotal, int discount) {
}
```

```java
package example.validation;

import example.orders.Discount;
import dev.meak.UserContext;
import dev.meak.validation.Validator;
import dev.meak.validation.ValidatorException;

import java.lang.reflect.AnnotatedElement;

class DiscountValidator implements Validator<Discount> {

    @Override
    public void validate(Discount form, AnnotatedElement target, UserContext userContext)
            throws ValidatorException {
        if (form.discount() > form.subtotal()) {
            throw new ValidatorException();
        }
    }
}
```

Object validation usually belongs in `<m:global-messages/>`, because the problem is attached to the submitted form as a
whole rather than to one input field. You can still provide both a field message key and a global message key; the global
message is the one users normally see for cross-field rules.

## Built-in validation message keys

| Rule | Field key | Summary key |
| --- | --- | --- |
| `@Mandatory` | `validation.mandatory` | `validation.mandatory.global` |
| `@EMail` | `validation.email` | `validation.email.global` |
| `@RegExpr` | `validation.invalid` | `validation.invalid.global` |
| `@MinLength` | `validation.minLength` | None |
| `@MaxLength` | `validation.maxLength` | None |

Use these keys in the application message bundles to override the defaults. A field-only rule needs an
`<m:message>` for that input. Use `@Mandatory` separately to require a value.

## Action Validation Failures

Most validation should happen before the action method runs: use `@Mandatory`, built-in validation annotations, or custom
annotations based on `@Validate`. There are cases where the rule belongs to the action itself, for example when a delete
action is only allowed while related data is still empty. Creating a special validation annotation just for that action
would add a lot of ceremony and would hide the rule in the wrong place.

For this special case, throw `ValidationFailedException` from an `@Action` method or from a service called by that
action. MEAK catches it during action processing and returns normal validation messages. The same exception thrown while
loading model data is treated as an application error, because model data loading should not be a user-correctable
validation flow.

```java
import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.validation.ValidationFailedException;

class ProjectActions {

    private final ProjectService projects;

    @Action
    void deleteProject(@ActionParameter("projectId") long projectId) {
        if (!projects.pipelineIsEmpty(projectId)) {
            throw new ValidationFailedException("project.delete.pipelineNotEmpty");
        }
        projects.delete(projectId);
    }
}
```

The exception can add global messages, field messages, or both. Message keys are resolved with the same message resolver
used by normal validation.

```java
import dev.meak.validation.ValidationFailedException;

throw new ValidationFailedException("project.delete.pipelineNotEmpty")
        .addFieldMessage("/project/name", "project.name.notDeletable");
```

### Show an error next to a field

Use a **full binding path** when several forms are present. The first segment is the form binding, independent of the Java variable
name or HTML ID. A nested example is `/registration/address/city`. Use the same convention in pages,
frontlets and modals. The return type of the action, including `PageResponse`, does not change this.

```java
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.validation.ValidationFailedException;

@Action
void register(@FormData("registration") Registration form) {
    if (!form.password().equals(form.passwordRepeat())) {
        throw new ValidationFailedException("/registration/passwordRepeat", "registration.mismatch")
                .addGlobalMessage("registration.check");
    }
    accounts.register(form);
}
```

This action assumes a registration record with two mandatory password fields. In the corresponding template:

```html
<m:form binding="registration">
    <m:global-messages/>
    <input type="password" m:binding="password"/>
    <m:message message-for="password"/>
    <input type="password" m:binding="passwordRepeat"/>
    <m:message message-for="passwordRepeat"/>
    <button m:action="register">Register</button>
</m:form>
```

In `src/main/resources/messages.properties`:

```properties
registration.mismatch=The passwords do not match.
registration.check=Please check the highlighted fields.
```

Omit `.addGlobalMessage(...)` to display only the field error. A summary is independent of field errors.
Test both locations, correct the same open form and verify that the service saves exactly once.

<!-- since:0.4.0 -->
With one form, you can also pass `passwordRepeat` or `address/city`. Use absolute paths when several forms
participate. An invalid path now identifies the controller, action, field and available form names.
<!-- end-since -->

Use this exception sparingly. It is a bridge for action-specific business validation, not a replacement for ordinary form
validation annotations.
