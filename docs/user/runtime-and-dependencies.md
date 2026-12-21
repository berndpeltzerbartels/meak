# Runtime And Dependency Model

[Documentation map](../../README.md)

MEAK separates the public programming model from runtime integration. Most controller code and templates look the same
whether the application runs inside Spring, standalone on the JVM, or as a GraalVM native image.

Controllers, components, and form/data objects can be written in Java, Groovy, or Kotlin. Java and Kotlin are supported
on the JVM and with MEAK Boot Native; Groovy is supported on the JVM path.

## Runtime Choice

Choose one main application runtime:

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

`build.gradle` for Spring:

```groovy
plugins {
    id "java"
    id "org.springframework.boot" version "3.3.0"
    id "io.spring.dependency-management" version "1.1.5"
    id "dev.meak.plugin" version "0.4.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "org.springframework.boot:spring-boot-starter-web"
    implementation "dev.meak:meak-spring"
}
```

`build.gradle` for MEAK Boot on the JVM:

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.4.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot" // or meak-spring
}
```

`build.gradle` for the advanced case of a standalone HTTP-controller-only application:

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.4.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-http-controller"
}
```

When the MEAK Gradle plugin is used, it aligns MEAK dependency versions to the plugin version. Add explicit versions only
in builds that do not use the plugin.

Use `meak-spring` when the application already uses Spring Boot or needs Spring integration. `meak-spring` also brings the
plain HTTP-controller API onto the classpath, so Spring applications can expose advanced plain HTTP endpoints next to
MEAK
pages when they deliberately need that lower-level API.

Use `meak-boot` when you want a small standalone runtime with MEAK dependency injection, properties, package scanning, and
an embedded HTTP runtime.

**MEAK pages, frontlets, modals, forms, and actions do not need plain HTTP controllers.** MEAK already provides the
browser/server transport for normal MEAK applications. Use `meak-http-controller` as an application runtime only for the
special case where you deliberately do not use the MEAK page/frontend layer and want a standalone application made of
plain HTTP endpoints and your own static resources.

`meak-http-controller` provides `dev.meak.http.Controller`, `@Get`, `@Post`, the other HTTP controller annotations, SSE,
static public resources, and the embedded Netty HTTP runtime. It is intentionally named HTTP rather than REST because
MEAK
does not try to define or enforce the full REST architectural style.

This API is still an advanced tool. In a normal MEAK application, prefer pages, frontlets, forms, actions, and model
data.
Use plain HTTP controllers for external clients, webhooks, custom static-resource handling, or intentionally
framework-light
applications such as a small API plus hand-written browser assets.

If this HTTP-controller-only special case should be built as a GraalVM native executable, add
`meak-http-controller-native` instead of `meak-http-controller`. This opt-in enables the native build tasks without making
native class catalogs part of ordinary HTTP-controller applications.

Use `meak-boot-native` when you want the MEAK Boot programming model and want to build a GraalVM native executable for
small containers, fast startup, and cloud-native deployment. Continue
with [Cloud Native And Native Images](cloud-native.md)
for Gradle examples, native database modules, build requirements, and current limitations.

## Controller API

The selected runtime brings the controller annotations into the application.

Important annotations include:

| Annotation           | Use                                                      |
|----------------------|----------------------------------------------------------|
| `@Page`              | Maps a controller to a page URL.                         |
| `@WelcomePage`       | Marks the default entry page.                            |
| `@Frontlet`          | Marks a reusable frontlet controller.                    |
| `@Modal`             | Marks a modal dialog controller.                         |
| `@Include`           | Registers a reusable HTML include.                       |
| `@ModelData`         | Exposes data to a template.                              |
| `@FormData`          | Provides or receives form-bound data.                    |
| `@Action`            | Exposes a method to template-triggered interactions.     |
| `@PathVariable`      | Binds a value from the current page URL.                 |
| `@QueryParameter`    | Binds a query parameter from the current page URL.       |
| `@ActionParameter`   | Binds a parameter sent by the triggering action element. |
| `@FrontletParameter` | Binds a stable parameter of the current frontlet.        |
| `@ModalParameter`    | Binds a stable parameter of the current modal.           |

## Validation API

The selected runtime also brings validation support into the application.

## MEAK Boot

`meak-boot` is the standalone runtime. A minimal application:

```java
package example;

import dev.meak.boot.MeakBootApplication;
import dev.meak.boot.MeakBootRunner;

@MeakBootApplication
class Application {

    public static void main(String[] args) {
        MeakBootRunner.run(Application.class, args);
    }
}
```

`meak-boot` supports:

- package scanning
- dependency injection
- `@Component`, `@Bean`, `@Inject`, `@Value`
- `application.properties`
- `application-<profile>.properties`
- profiles through `meak.profiles` or `MEAK_PROFILES`

### JSON binding in MEAK Boot

MEAK reads the action name and routing fields first. It converts the submitted values to
Java types after selecting the controller method, using the annotations on its parameters.
Applications do not need to configure a JSON mapper for this.

From 0.5.0, standalone MEAK Boot no longer provides a Jackson `ObjectMapper` bean.
If your application injects that bean for its own JSON processing, declare
`com.fasterxml.jackson.core:jackson-databind` explicitly and provide an `ObjectMapper`
through an application `@Bean` method. Spring Boot applications can continue to use
Spring's configured mapper.

### MEAK Boot configuration example

Activate a profile with a system property.

```bash
java -Dmeak.profiles=dev -jar app.jar
```

Alternatively set the environment variable before launching the process.

```bash
export MEAK_PROFILES=dev,local
```

In `application.properties` or the active profile file, define the values.

```properties
app.title=Demo Application
app.port=8080
```

Read the properties in a component under the scanned package.

```java
package com.example.demo.config;

import dev.meak.context.Component;
import dev.meak.context.Value;

@Component
public class DemoConfig {

    @Value("app.title")
    private String title;

    @Value("${app.port}")
    private int port;

    public String getTitle() {
        return title;
    }

    public int getPort() {
        return port;
    }
}
```

Register third-party objects using a factory method.

```java
package com.example.demo.config;

import dev.meak.context.Bean;
import dev.meak.context.Component;

import java.time.Clock;

@Component
public class AppConfiguration {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }
}
```

Pass the HTTP port as the first application argument.

```bash
java -jar app.jar 9090
```

## Static Resources

Put public assets here:

```text
src/main/resources/public/
```

Reference them from HTML without the `public` segment:

```html
<link rel="stylesheet" href="/css/app.css"/>
<img src="/images/logo.png" alt="Logo"/>
```

MEAK also uses classpath `public` resources when it builds the root page:

- every `public/**/*.css` resource is added to the root page as a stylesheet
- every `public/**/*.js` resource is added to the root page as a script
- `public/default-main.css` is provided by MEAK itself and contains default structural styles for framework-owned DOM
  elements and built-in pages, for example modal dialogs, toast messages, and login forms

You normally do not need to add stylesheet links for application CSS under `public`. Put app-specific CSS there and let
MEAK add it to the root page. The generated URLs omit the `public` segment, for example
`src/main/resources/public/css/app.css` becomes `/css/app.css`.

If you want to replace the MEAK default styling completely, provide your own
`src/main/resources/public/default-main.css`.
An empty file is enough when you want no default styling at all.

If you want to start from the MEAK default file instead of an empty replacement, copy it from the resolved dependency:

```groovy
tasks.register("copyMeakDefaultMainCss", Copy) {
    from {
        configurations.runtimeClasspath
                .filter { it.name.startsWith("meak-javascript-") }
                .collect { zipTree(it) }
    }
    include "public/default-main.css"
    into "src/main/resources"
}
```

`default-main.css` is not the optional theme. It is the replaceable MEAK default stylesheet and is loaded even when the
optional `meak-theme` dependency is not used. Additional theme stylesheets are only relevant when you add `meak-theme`;
see [MEAK theme](advanced/theme.md).

In MEAK Boot development runs, public assets under `src/main/resources/public` are read from the source file when it is
available. CSS edits therefore become visible after a browser reload without rebuilding the application. Packaged jar
resources remain static.

For JavaScript, prefer [Custom JavaScript and custom EL functions](advanced/custom-javascript.md) when you want to
extend
the MEAK browser runtime. Files listed through `META-INF/meak/js/extensions` are bundled into `/bundle.min.js`; files
under
`public` are loaded as normal root-page scripts.

Optional JavaScript extension artifacts can register browser libraries through the same mechanism. For example,
`dev.meak:meak-javascript-jquery` adds the jQuery WebJar and registers `jquery.min.js` as a MEAK JavaScript extension.

## Distributed Mode

The default deployment mode is same-origin: pages, frontlets, static assets, and MEAK endpoints are served from the same
host.

Distributed page and frontlet delivery is an advanced deployment mode. Use it when one browser application should be
composed from multiple MEAK runtimes, for example a shell application plus independently deployed frontlets or pages.

Continue with [Microfrontend Architecture](advanced/microfrontend-architecture.md) when you need this setup.
