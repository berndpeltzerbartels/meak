# Kotlin Support

[Documentation map](../../README.md)

MEAK supports Kotlin for controller classes, components, form objects, and standalone MEAK Boot applications. The same
server-driven programming model applies: controllers declare pages, model data, form data, and actions; HTML templates
declare the UI.

Kotlin works on the normal JVM path and with MEAK Boot Native. That means a Kotlin MEAK Boot application can be packaged
as
a runnable JVM jar or compiled to a GraalVM native executable with the MEAK Gradle plugin.

## Requirements

Use the Kotlin JVM plugin together with the MEAK Gradle plugin:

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
    id "org.jetbrains.kotlin.jvm" version "2.0.21"
    id "dev.meak.plugin" version "0.4.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot" // or meak-spring
    implementation "org.jetbrains.kotlin:kotlin-stdlib"
}
```

For native images, use `meak-boot-native`:

```groovy
dependencies {
    implementation "dev.meak:meak-boot-native"
    implementation "org.jetbrains.kotlin:kotlin-stdlib"
}
```

## Controller Example

`src/main/kotlin/example/KotlinPage.kt`

```kotlin
package example

import dev.meak.Action
import dev.meak.FormData
import dev.meak.HtmlFile
import dev.meak.ModelData
import dev.meak.Page
import dev.meak.PathVariable
import dev.meak.QueryParameter
import dev.meak.validation.Mandatory

@Page("/kotlin/{id}.html")
@HtmlFile("KotlinPage.html")
class KotlinPage {

    private var saved = Order(name = "initial", amount = 3)

    @ModelData("headline")
    fun headline(@PathVariable("id") id: Int, @QueryParameter("mode") mode: String?): String {
        return "Item $id ${mode ?: ""}".trim()
    }

    @FormData("form")
    fun form(): Order = saved

    @ModelData("saved")
    fun saved(): String = "${saved.name}:${saved.amount}"

    @Action("save")
    fun save(@FormData("form") form: Order) {
        saved = form
    }
}

class Order(
    @field:Mandatory
    var name: String = "",
    var amount: Int = 0
)
```

`src/main/kotlin/example/KotlinPage.html`

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head>
    <title>Kotlin</title>
</head>
<body>
<h1>${headline}</h1>
<p>${saved}</p>

<form m:binding="form">
    <input m:binding="name" m:error-class="error"/>
    <div m:message-for="name"></div>

    <input m:binding="amount" type="number" m:error-class="error"/>
    <div m:message-for="amount"></div>

    <button m:action="save">Save</button>
</form>
</body>
</html>
```

The action receives a deserialized `Order`. MEAK validates the form before the action runs. If validation fails, the
action is not called, the submitted values stay visible, and validation messages/classes are rendered like in Java and
Groovy controllers.

For form and model DTOs, prefer mutable properties with defaults or nullable properties. MEAK creates and fills these
objects from Java-side framework code. Kotlin non-null types are compile-time contracts for Kotlin callers, but Java
reflection can still leave a property unset or pass `null` into generated accessors. Defaults like
`var name: String = ""`
are therefore friendlier than `lateinit var name: String` or constructor-only DTOs without defaults.

## Template Location

For Kotlin controllers, you can place templates next to the controller under `src/main/kotlin` or under
`src/main/resources` using the controller package path. MEAK copies `*.html` files from `src/main/kotlin` to the runtime
resources when the Kotlin JVM plugin is applied.

You normally do not need `@HtmlFile` when the template follows the default name and package location. Use
`@HtmlFile("KotlinPage.html")` only when you want to name the template explicitly; the file name is then resolved
relative to the controller package in both source layouts.

## MEAK Boot

Standalone MEAK Boot applications can use `@MeakBootApplication` on a Kotlin class:

```kotlin
package example

import dev.meak.boot.MeakBootApplication
import dev.meak.boot.MeakBootRunner

@MeakBootApplication
class Application {
    companion object {
        @JvmStatic
        fun main(args: Array<String>) {
            MeakBootRunner.run(Application::class.java, args)
        }
    }
}
```

The MEAK Gradle plugin can then package the application:

```bash
./gradlew meakJar
```

## Native Images

Kotlin is supported by MEAK Boot Native. Use `meak-boot-native` and the normal native tasks:

```bash
./gradlew meakNativeCompile
./gradlew meakNativeRun
./gradlew meakNativeSmokeTest
```

The plugin scans Kotlin source files for MEAK components, copies Kotlin-side templates into runtime resources, generates
native resource metadata, and creates the native runner. Native startup uses generated catalogs instead of runtime
classpath scanning, just like Java native applications.

## Tested Behavior

MEAK has end-to-end coverage for these Kotlin paths:

- component scanning and singleton creation
- constructor injection
- `@Bean` method invocation
- default template resolution next to a Kotlin controller
- explicit `@HtmlFile` template resolution next to a Kotlin controller
- page rendering with `@ModelData`
- getter-like `@ModelData`
- form initialization with `@FormData`
- action invocation with deserialized `@FormData`
- MEAK Boot Native compilation and native smoke startup
