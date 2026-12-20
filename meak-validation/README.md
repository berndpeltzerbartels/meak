# MEAK Validation

This module contains the validation annotations, validator extension points, message resolution, and default validation
messages used by MEAK when request, form, action, and model values are deserialized.

`meak-validation` is not a primary runtime module, but it is part of the public programming model. Applications usually
receive it transitively through the selected runtime:

- `meak-boot`
- `meak-spring`

Most users therefore do not need to add this module explicitly. They should depend on one runtime module and import the
validation annotations from `dev.meak.validation`.

## Dependency Model

Put this block first in `settings.gradle`. If `pluginManagement` already exists, add `mavenCentral()` to its repositories and keep the existing entries.

```groovy
// Temporary: remove this block once the MEAK plugin version is available on the Gradle Plugin Portal.
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}
```

Apply the [MEAK Gradle plugin](../docs/user/gradle-plugin.md) in `build.gradle` to manage the MEAK versions.

Use one runtime dependency in an application:

```groovy
dependencies {
    implementation("dev.meak:meak-boot")
}
```

or:

```groovy
dependencies {
    implementation("dev.meak:meak-spring")
}
```

Both runtime modules expose `meak-validation` transitively, so application classes can use validation annotations such as
`@EMail`, `@MinLength`, `@MaxLength`, `@RegExpr`, and `@LabelKey` without declaring `meak-validation` separately.

Add `meak-validation` directly only when you intentionally build a library that should compile against the MEAK validation
annotations without selecting a runtime.

## Built-In Validation Annotations

| Annotation | Target | Purpose |
| --- | --- | --- |
| `@EMail` | field, parameter, record component | Validates that a string looks like an email address. |
| `@MinLength` | field, parameter, record component | Validates the minimum length or size of strings, collections, arrays, or maps. |
| `@MaxLength` | field, parameter, record component | Validates the maximum length or size of strings, collections, arrays, or maps. |
| `@RegExpr` | field, parameter, record component | Validates a string against a regular expression. |
| `@LabelKey` | field, parameter, record component, type | Resolves a user-facing label for validation messages. |

`@Mandatory` and `@AllElementsMandatory` are also validation-related annotations, but they live in
[`meak-controller-api`](../meak-controller-api/README.md) because the deserialization layer needs them as part of the
core controller binding contract.

## Custom Validators

Custom validation annotations are built by annotating another annotation with `@Validate`.

```java
package com.example;

import dev.meak.validation.Validate;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Retention(RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Validate(validatorClass = SkuValidator.class, messageKey = "validation.sku")
public @interface Sku {
}
```

The validator implements `Validator<T>`:

```java
package com.example;

import dev.meak.UserContext;
import dev.meak.validation.Validator;
import dev.meak.validation.ValidatorException;

import java.lang.reflect.AnnotatedElement;

public class SkuValidator implements Validator<String> {

    @Override
    public void validate(String value, AnnotatedElement target, UserContext userContext) throws ValidatorException {
        if (!value.matches("[A-Z]{3}-[0-9]{4}")) {
            throw new ValidatorException();
        }
    }
}
```

Validators can also throw `ValidatorException` with message parameters. Those parameters are available to the validation
message template.

## Validation Messages

Validation messages are resolved from properties files on the classpath.

Application files can override or extend the default messages:

- `messages.properties`
- `messages_de.properties`
- `messages_<language>.properties`

MEAK also ships default messages:

- `default-messages.properties`
- `default-messages_en.properties`
- `default-messages_de.properties`
- `default-messages_fr.properties`
- `default-messages_es.properties`
- `default-messages_pl.properties`

For a request locale such as Polish, messages are resolved in this order:

1. `messages_pl.properties`
2. `default-messages_pl.properties`
3. `messages.properties`
4. `default-messages.properties`

The first matching key wins. Application `messages*.properties` files are the normal extension point; the
`default-messages*.properties` files are framework fallbacks. The resolved bundle is also exposed to MEAK templates as
`messages`, for example `${messages.title}` or `${messages['customer.form.title']}`.

`@LabelKey` can point to a label entry that is substituted into validation messages via the `${label}` placeholder. This
keeps validators reusable: one annotation can validate several fields, while the message names the field in its current
business context.

```java
import dev.meak.validation.LabelKey;
import dev.meak.validation.MinLength;

record AddressForm(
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

## Minimal Example

```java
package com.example;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.validation.EMail;
import dev.meak.validation.LabelKey;
import dev.meak.validation.MinLength;

@Page("/register.html")
public class RegisterPage {
    private final UserService userService;

    RegisterPage(UserService userService) {
        this.userService = userService;
    }


    @Action
    public void register(@FormData("user") UserForm user) {
        userService.register(user);
    }

    public record UserForm(
            @EMail
            @LabelKey("user.email")
            String email,

            @MinLength(8)
            @LabelKey("user.password")
            String password
    ) {
    }
}
```

During deserialization, MEAK validates annotated fields, parameters, and record components before the controller method
continues with the bound value.

**Java imports** · `dev.meak.validation.AllElementsMandatory`, `dev.meak.validation.Mandatory`, `dev.meak.validation.MaxLength`, `dev.meak.validation.RegExpr`
