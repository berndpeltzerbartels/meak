# Groovy Support

[Documentation map](../../README.md)

MEAK supports Groovy 4+ for controller classes and form/data objects. The same server-driven programming model applies:
controllers declare pages, model data, form data, and actions; HTML templates declare the UI.

This can be useful when a team wants a lighter JVM syntax while keeping the MEAK model: no separate client build, no
hand-written REST layer for normal interactions, and the same validation and form handling used by Java applications.

Groovy support does not change the runtime path for Java or Kotlin applications. For GraalVM native executables, use
Java or Kotlin; Groovy is supported on the JVM path.

## Requirements

Use Groovy 4 or newer:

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

`build.gradle`

```groovy
plugins {
    id "java"
    id "groovy"
    id "dev.meak.plugin" version "0.5.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot" // or meak-spring
    implementation "org.apache.groovy:groovy:4.0.24"
}
```

Groovy 3 is not supported for MEAK annotations. Several MEAK validation and formatting annotations also support Java
record components. Groovy 3 can fail during compilation when it sees annotations with `ElementType.RECORD_COMPONENT`;
Groovy 4 handles this correctly.

## Controller Example

`src/main/groovy/example/GroovyPage.groovy`

```groovy
package example

import dev.meak.Action
import dev.meak.FormData
import dev.meak.HtmlFile
import dev.meak.ModelData
import dev.meak.Page
import dev.meak.PathVariable
import dev.meak.QueryParameter
import dev.meak.validation.Mandatory

@Page('/groovy/{id}.html')
@HtmlFile('GroovyPage.html')
class GroovyPage {

    private Order saved = new Order(name: 'initial', amount: 3)

    @ModelData('headline')
    String headline(@PathVariable('id') Integer id, @QueryParameter('mode') String mode) {
        "Item ${id} ${mode}"
    }

    @FormData('form')
    Order form() {
        saved
    }

    @ModelData('saved')
    String saved() {
        "${saved.name}:${saved.amount}"
    }

    @Action('save')
    void save(@FormData('form') Order form) {
        saved = form
    }
}

class Order {
    @Mandatory
    String name

    int amount
}
```

`src/main/resources/example/GroovyPage.html`

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd">
<head>
    <title>Groovy</title>
</head>
<body>
<h1>${headline}</h1>
<p>${saved}</p>

<form m:binding="form">
    <input m:binding="name" m:error-class="error"/>
    <div m:message-for="name"></div>

    <input m:binding="amount" m:error-class="error"/>
    <div m:message-for="amount"></div>

    <button m:action="save">Save</button>
</form>
</body>
</html>
```

The action receives a deserialized `Order`. MEAK validates the form before the action runs. If validation fails,
the action is not called, the submitted values stay visible, and validation messages/classes are rendered like in Java
controllers.

## Template Location And Scaffolding

Declare model properties with backing fields, for example `Long id`. During joint compilation Groovy 5 marks generated property accessors. Groovy 4 stubs can omit that marker, so the template validator also recognizes matching getter and setter pairs. A manually written pair without a stored field can therefore pass validation even though JSON omits the property. Check the rendered value in a page test.

For Groovy controllers, you can place templates next to the controller under `src/main/groovy` or under
`src/main/resources` using the controller package path. MEAK copies `*.html` files from `src/main/groovy` to the runtime
resources when the Gradle Groovy plugin is applied.

You normally do not need `@HtmlFile` when the template follows the default name and package location. Use
`@HtmlFile('GroovyPage.html')` only when you want to name the template explicitly; the file name is then resolved
relative
to the controller package in both source layouts.

When the Gradle project applies both the Groovy plugin and the MEAK plugin, the normal MEAK scaffolding tasks also scan
Groovy controllers:

```bash
./gradlew meakTemplates meakTests
```

For Groovy controllers, generated templates are written below `src/main/resources` using the controller package path.
Generated starter integration tests are Groovy tests below `src/test/groovy`. They use `@MeakTest`, register the
Groovy page controller in the MEAK test context, and use the test starter dependency that the MEAK Gradle plugin adds
automatically.

The same controller-first workflow applies to Groovy: sketch the page or frontlet class and its `@ModelData`,
`@FormData`, and `@Action` methods before running `meakTemplates`. The generated template then reflects that controller
shape with expressions, repeated blocks, bound forms, validation placeholders, and action buttons.

## MEAK Boot

Standalone MEAK Boot applications can also use `@MeakBootApplication` on a Groovy class. The MEAK Gradle plugin enables
Java annotation processing for Groovy compilation when the Groovy plugin is present, so `meakJar` can generate and
package
the boot runner.

The resulting jar contains Java classes, Groovy classes, resources, and the generated `dev.meak.boot.Runner`.

## Native Images

Groovy applications are currently supported on the JVM path, not on the MEAK Boot Native path. Even statically compiled
Groovy code brings parts of the Groovy runtime into the GraalVM native-image analysis, including Groovy's meta-class and
dynamic call-site infrastructure. That currently makes native builds fail before the application can be treated like a
normal MEAK native application.

Use Java or Kotlin for applications that should be compiled with `meak-boot-native`. Groovy support may become possible
later, but it needs dedicated Groovy/GraalVM work and is not part of the supported native workflow today.

## Tested Behavior

MEAK has tests for these Groovy paths:

- component scanning and singleton creation
- constructor injection
- field injection
- `@Bean` method invocation
- `@Init` method invocation
- object deserialization from a controller method parameter
- page rendering with `@ModelData`
- form initialization with `@FormData`
- action invocation with deserialized `@FormData`
- validation failures on Groovy form objects

These tests run with Groovy 4.
