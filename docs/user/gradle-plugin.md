# Gradle Plugin And Tools

[Documentation map](../../README.md)

The MEAK Gradle plugin keeps the normal project workflow small. It adds the annotation processor, copies HTML templates
that live next to Java controllers into the application resources, configures the MEAK integration-test starter, and
provides comfortable tools for scaffolding, validation, local runs, and CI pipelines.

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

Use the plugin when you want the usual MEAK layout:

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.4.0"
}
```

You still choose the runtime dependency yourself:

```groovy
dependencies {
    implementation "dev.meak:meak-spring"
}
```

or:

```groovy
dependencies {
    implementation "dev.meak:meak-boot" // or meak-spring
}
```

## What The Plugin Configures

The plugin applies the Java plugin and configures the normal MEAK build support:

| Area                  | What happens                                                                                                                                |
|-----------------------|---------------------------------------------------------------------------------------------------------------------------------------------|
| HTML templates        | `.html` files under `src/main/java` are copied into the runtime resources.                                                                  |
| Annotation processing | `meak-apt` is added as annotation processor with the same version as the plugin.                                                             |
| Integration tests     | `meak-boot-starter-test` is added for tests and JUnit Platform is enabled. The starter brings `meak-test`, `@MeakTest`, and JUnit Jupiter. |
| Dependency versions   | MEAK dependencies used by the plugin are aligned to the plugin version.                                                                      |
| MEAK catalogs          | The plugin generates component catalogs for reusable MEAK libraries. Projects that also declare `meak-boot-native` generate native catalogs.  |
| MEAK validation        | `meakValidate` runs MEAK validation checks. The task is intended for local development and CI pipelines.                                      |
| MEAK Boot jars         | Projects that use `meak-boot` or `meak-boot-http` get `meakJar` and `meakRun` tasks.                                                            |

This means a normal application does not need to wire the MEAK annotation processor, `meak-test`, or
`meak-boot-starter-test` manually.
It also means MEAK runtime dependencies can normally be declared without a version. The plugin version selects the
matching MEAK artifact version.

## MEAK Catalogs For Libraries

Applying `dev.meak.plugin` marks the project as a MEAK artifact. The plugin therefore generates catalog resources for
framework-managed classes such as components, pages, frontlets, modals, repositories, and proxy interfaces.

Those catalogs are especially important for MEAK Boot Native. A native application can consume a reusable MEAK library
without source access when the library jar contains the generated MEAK catalog resources. If the library contributes MEAK
components to a native executable, it must also declare `meak-boot-native`; that explicit dependency opts the library
into
native catalog generation.

A plain Java library without the MEAK plugin does not automatically contribute MEAK components to a native application.
That is fine for ordinary helper classes. If the library contains classes that MEAK should manage on the JVM, build it as
a MEAK artifact by applying `dev.meak.plugin`. If those classes should also be available in a native executable, add
`meak-boot-native` as well.

## `meakTemplates`

The `meakTemplates` task generates missing HTML templates for page and frontlet controllers:

```bash
./gradlew meakTemplates
```

The task is most useful when you write the controller, or at least its public shape, before writing the template. Add
the page or frontlet annotation, sketch the `@ModelData`, `@FormData`, and `@Action` methods, and then run
`meakTemplates`. The generated HTML tries to reflect that controller shape instead of only creating an empty file. This
keeps binding names, form names, and action names close to the Java code and removes a large part of the repetitive
template boilerplate.

If you create this class:

```java
package example.dashboard;

import dev.meak.Page;

@Page("/dashboard.html")
class DashboardPage {
}
```

the task creates:

```text
src/main/java/example/dashboard/DashboardPage.html
```

The generated file is only a starting point. It is written next to the Java controller so the controller and template
can
be edited together. Existing templates are not overwritten.

When the controller already exposes `@ModelData`, `@FormData`, or `@Action` methods, the generated template uses them as
a starter sketch:

| Controller member                 | Generated template sketch                                                              |
|-----------------------------------|----------------------------------------------------------------------------------------|
| scalar `@ModelData`               | A simple expression such as `${title}`.                                                |
| iterable `@ModelData`             | A small `m:foreach` block with one repeated item.                                    |
| `@FormData`                       | A form with `m:binding`, labels, inputs, `m:message-for`, and error styling hooks. |
| `@Action` with matching form data | A form submit button using `m:action`.                                               |
| standalone `@Action`              | A button with `type="button"` and `m:action`.                                        |

Form fields are derived from record components or non-static fields. The generator uses simple input type hints:
booleans become checkboxes, numeric values become number inputs, date-like values become date inputs, and other values
become text inputs. If a form action has a `@FormData("name")` parameter, the generated form uses that action. Otherwise
the form gets a neutral `save` action name that you can edit.

The generator intentionally produces plain HTML. It does not try to design the page, choose domain wording, or decide
the final layout for you. Treat the result as a first executable template that already knows the controller contract.

When the project also applies the Groovy or Kotlin plugin, `meakTemplates` scans those page and frontlet controllers too.
For Groovy and Kotlin controllers, generated templates are written under `src/main/resources` with the controller
package
path.

## `meakDomain`

Generate a list and edit form in the application module. Preview the files before creating them. Add `--code` to inspect the proposed sources. The preview skips writing generated feature files.

```bash
./gradlew meakDomain --name=Customer --preview
./gradlew meakDomain --name=Customer
./gradlew meakValidate test
```

The task compiles main sources. Use one annotated application in a named package, the matching MEAK Boot or Spring runtime, and one supported persistence module (`meak-sql`, `meak-mongodb` or the native MongoDB module). It checks declarations without connecting to a database.

Use `--preview` for the file list or `--preview --code` to print the full proposed source under each path. Both work with existing targets. `--code` alone also implies preview. The preview shows freshly generated code and omits the contents of existing files.

Use standard Java, Kotlin or Groovy source directories. Native builds exclude Groovy. For an application in `example`, define `example.customer.Customer` first to choose the fields. A Java record such as `public record Customer(Long id, String name, String email) {}`, a Kotlin data class or a Groovy `@Canonical` class can supply a constructor in field order with `id` first. A Java POJO can also have a no-argument constructor and public getters and setters for every field, or writable public fields. In that case `id` can appear anywhere. The generator leaves the model untouched.

Use a Long ID for SQL and a String ID for MongoDB. Supported field types are String, Integer, Long, Boolean and LocalDate. Review the declared fields before generation. Every non-static application field other than `id` appears in the list and form. Exclude secrets, permissions and server-managed values.

| Part | Generated files and behavior |
| --- | --- |
| Model | `Customer` with ID and name if missing. An existing model supplies the fields and language. |
| Page | `CustomersPage` at `/customers.html`, `CustomerListFrontlet`, `CustomerFormFrontlet` and three HTML templates. One container switches between list and form. |
| Input | `CustomerForm` with validation. The record ID travels separately. |
| Service | `CustomerService` and `CustomerServiceImpl` for listing, loading, saving and deleting. |
| Mapping | `CustomerMapper` converts rows to read models and forms. Its `update` method copies editable fields onto the row selected by the service. |
| SQL | `CustomerRepository`, `CustomerEntity` and `CustomerSchema` with `createCustomers` in the same package. |
| MongoDB | `CustomerRepository` and `CustomerDocument` with UUID string IDs. |
| Test | `CustomersPageTest` opens the route and exercises the UI. |

<!-- since:0.3.0 -->
The generated CRUD test clicks Add, fills the form, checks the values after reopening, edits a field and deletes the row. It uses a single-row service with the generated mapper. Add separate tests for repository queries, database constraints and migrations. Generated string fields have a server-side `@MaxLength(254)` matching the HTML limit.
<!-- end-since -->

The generator injects `CustomerMapper` and repository through the service constructor. The service controls record identity and persistence.

Only the selected persistence variant is generated. Review the SQL change set before startup. Independent domains can each use `@Change("001-create")` under their own `@ChangeSet` ID. For foreign keys, define the order explicitly in the [SQL changes](sql.md).

Names use a simple trailing `s`. Secure the public CRUD actions and add behavior tests before deployment. Existing files are protected. Edit generated code directly after creation.

## `meakTests`

The `meakTests` task generates missing starter integration tests for page controllers:

```bash
./gradlew meakTests
```

For the same page controller, the task creates:

```text
src/test/java/example/dashboard/DashboardPageTest.java
```

The generated test uses `@MeakTest`, registers the page controller in the MEAK test context, and opens the page
through its `@Page` URL. The generator does not need separate Spring Boot and MEAK Boot variants because the generated
test runs against the MEAK integration-test context in both cases. It is meant as a first executable sketch, not as a
finished test suite:

```java
import dev.meak.boot.test.MeakTest;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@MeakTest(DashboardPage.class)
class DashboardPageTest {

    @Test
    void test(IntegrationTestContext context) {
        var client = context.openPage("/dashboard.html");

        assertNotNull(client.getDocument());
    }
}
```

The test starter needed for this generated code is added automatically when the MEAK Gradle plugin is applied. The
`meakTests` task only generates the test source file; dependency wiring happens earlier during Gradle project
configuration. In a normal plugin-based build, generated tests should therefore compile without any explicit
`meak-test` or `meak-boot-starter-test` entry in your `dependencies` block. Do not add those dependencies again unless
you are deliberately not using the plugin or are building a custom test setup.

List additional classes in `@MeakTest` or use `@Mock` for dependencies. Package scanning is opt-in.
If a collaborator should be produced by a factory method, put a MEAK `dev.meak.context.Bean` method on a scanned test
component. The generated test uses the MEAK integration-test context; it does not start Spring and does not automatically
use Spring `org.springframework.context.annotation.Bean` methods. For fully explicit object graphs, Spring-created
objects, or prebuilt instances, use `IntegrationTestContext.builder()` manually instead. See
[Test A Page](examples-and-tests.md#test-a-page) for copy/paste examples, including Spring `@Configuration` and
Spring `@Bean` support in a manually built test context.

When the project also applies the Groovy plugin, `meakTests` scans Groovy page controllers too and writes Groovy starter
tests under `src/test/groovy`. Kotlin controllers are scanned for template validation and runtime catalogs; write Kotlin
tests manually or use generated Java tests as a starting point.

The Groovy plugin adds helper tasks `meakGroovyTemplates`, `meakGroovyTests` and `meakGroovyValidate`. Use the main tasks above. For a full CRUD package, `meakDomain` supplies a page test even for Kotlin.

This supports a TDD-style workflow:

```bash
./gradlew meakTemplates meakTests
```

Then edit the generated test until it describes the page behavior you want, implement the template and Java code, and
run the normal Gradle `test` task.

## `meakValidate`

The `meakValidate` task runs MEAK validation checks without starting the application:

```bash
./gradlew meakValidate
```

It is meant for the normal development loop and for CI pipelines. By default, it stops at the first validation error so
CI logs stay short and the first problem is easy to see. To collect all validation errors in one run, use:

```bash
./gradlew meakValidate --all-errors
```

The task validates the HTML with the same MEAK HTML parser that is used at runtime. A parser error here means the
application would fail when the page or frontlet is loaded.

<!-- since:0.3.0 -->
Unknown `m:` attributes such as `m:confirm` fail validation, as do unknown MEAK elements. Ordinary HTML attributes, including `data-*` and `aria-*`, remain available.

A controller with both `@Frontlet` and `@Modal` fails validation. For a dialog, remove `@Frontlet` and keep `@Modal`.
<!-- end-since -->

The current checks cover the places where mistakes are easy to miss in a browser:

| Area                       | Examples                                                                                                                                                                                                                                                                                   |
|----------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Attribute dependencies     | `m:error-class` and `m:error-style` require `m:binding` or `m:error-binding`.                                                                                                                                                                                                      |
| Mandatory attributes       | Framework elements such as `<m:foreach>`, `<m:if>`, `<m:form>`, `<m:input>`, `<m:submit>`, and `<m:parameter>` must declare the attributes that identify their data, action, or target. See [Element required attributes](tags-and-attributes.md#element-required-attributes). |
| Attribute syntax           | `m:foreach`, `m:repeat`, and `m:drag` use `name:expression`; `m:drop` uses `actionName(...)`.                                                                                                                                                                                      |
| Framework element syntax   | `<m:a>` and `<m:button>` need a navigation or action target; `<m:parameter>` needs `name`; storage bindings need a supported store.                                                                                                                                                  |
| Unknown framework elements | Unknown `m:*` elements fail validation so typos such as `<m:for-each>` do not silently render as inert HTML.                                                                                                                                                                           |
| Attribute placement        | navigation attributes belong on links or buttons; form bindings belong on form controls or labels.                                                                                                                                                                                         |
| Selection styling          | `m:selection-class` needs a surrounding `m:selection-group`.                                                                                                                                                                                                                           |
| Template data              | expressions such as `${customer.firstName}` must have matching `@ModelData`; exposed model/form data must be used by the template.                                                                                                                                                         |
| Template properties        | Use serialized instance fields (including inherited fields) and record components for paths like `${customer.address.city}`. Getter-only DTO properties are unavailable to templates. Repeat variables are checked against the element type of the repeated model data.                                        |
| Form fields                | bindings inside `<form m:binding="...">` or `<m:form binding="...">` are checked against the matching `@FormData` object.                                                                                                                                                              |

The validation is intentionally a preflight check, not a replacement for tests. It catches most common mistakes around
template variables, form bindings, missing attributes, and misspelled properties before the application starts. A
successful validation run does not prove that the page is behaviorally correct: dynamic expressions, custom JavaScript,
EL function semantics, database state, permissions, and browser behavior still belong in integration and e2e tests.

## `meakJar`

When the project declares `meak-boot` or `meak-boot-http`, the plugin adds:

```bash
./gradlew meakJar
```

The task creates an executable MEAK Boot jar with the MEAK Boot runner as main class. Spring Boot applications normally
use
the Spring Boot plugin tasks instead.

For the advanced HTTP-controller-only runtime, the same task is available when the project declares
`meak-http-controller` or `meak-http-controller-native`. In that case the generated main class uses the HTTP-controller
runner instead of the MEAK Boot page/frontend runner.

The jar is written to `build/libs` and uses Gradle's normal archive name:

```text
build/libs/<project-name>-<version>.jar
```

For example:

```bash
java -jar build/libs/my-app-1.0-SNAPSHOT.jar
```

`meakJar` requires exactly one application class annotated with `@MeakBootApplication` for MEAK Boot projects, or exactly
one `@MeakHttpApplication` class for HTTP-controller-only projects. The MEAK annotation processor uses that class to
generate the executable entry point.

When the project also applies the Groovy or Kotlin plugin, the `@MeakBootApplication` class may be written in that
language. The MEAK plugin packages Java, Groovy, or Kotlin classes, templates, resources, and the generated runner into
the MEAK jar.

## `meakRun`

When the project declares `meak-boot`, `meak-boot-http`, `meak-http-controller`, or `meak-http-controller-native`, the
plugin also adds:

```bash
./gradlew meakRun
```

`meakRun` always depends on `meakJar` and starts the jar created by that task. It runs the generated MEAK runner with the
MEAK jar on the classpath, so Gradle and IDEs can treat it like a normal Java run task. You do not need to configure the
jar dependency yourself.

To run on a specific port, pass the port option:

```bash
./gradlew meakRun --port=9090
```

Wait for the server to start, then open the mapped page, for example `http://localhost:9090/index.html`. A successful server stays running. Use Ctrl+C to stop it. For [MEAK Boot Native](cloud-native.md#native-tasks) use `./gradlew meakNativeRun --port=9090`. For Spring Boot use `./gradlew bootRun --args='--server.port=9090'`.

Additional application arguments can be passed as a single string:

```bash
./gradlew meakRun --args="9090"
```

To debug the application from an IDE, use Gradle's standard Java debug option and attach to port `5005`:

```bash
./gradlew meakRun --debug-jvm
```

## When To Add Test Dependencies Yourself

If you use the MEAK Gradle plugin, the test starter is already added for tests. Generated tests should compile without
an explicit MEAK test dependency in your `dependencies` block.

Without the plugin, add the dependency that matches the style of test you want:

```groovy
dependencies {
    testImplementation "dev.meak:meak-boot-starter-test:0.4.0"
}
```

Use this when you want `@MeakTest`, generated-test style, and JUnit Jupiter. If you only want the lower-level
`IntegrationTestContext` API and manage JUnit yourself, add `dev.meak:meak-test` explicitly instead. In builds without the
plugin, use the same MEAK version for all MEAK modules.

See [Examples and tests](examples-and-tests.md) for the testing API and examples.

## Maven plugin

**Development preview for 0.5.0-SNAPSHOT.** The Maven plugin is not in the 0.4.0 release. Build the framework locally with `./gradlew publishToMavenLocal` and use `mvn -Dmaven.repo.local="$HOME/.m2/meak-active" verify` in the consumer project. Use a full JDK matching your target and Maven 3.9.9 or later.

Select **Maven** in Initializr or send `"buildTool":"maven"` over REST or MCP. Gradle remains the default. Both tools support Java, Kotlin and Groovy on the JVM, including Spring Boot for SPAs and standalone HTTP services. For native builds choose standalone Java or Kotlin on GraalVM 21 and a supported driver. Spring Boot, Groovy and custom SQL drivers require the JVM.

| Goal | Purpose |
| --- | --- |
| `mvn verify` | Validate controllers and templates, compile, run tests and package. |
| `mvn meak:validate -Dmeak.allErrors=true` | Report all validation failures without packaging. |
| `mvn meak:templates` | Create missing HTML files without overwriting existing templates. |
| `mvn meak:tests` | Generate missing test sources. Complete assertions and run `mvn test`. |
| `mvn meak:domain -Dname=Customer -Dpreview=true` | Preview a CRUD package. Use `-Dcode=true` for source. Omit both flags to write new files. Requires an application class and SQL or MongoDB. |
| `mvn meak:run -Dmeak.port=9090` | Compile and start a standalone app on port 9090. |
| `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090` | Use Spring Boot's plugin for Spring applications. |
| `mvn meak:native-compile` | Build the executable under `target/native/`. |
| `mvn meak:native-compile-for-host` | Tune the executable for the build CPU with `-march=native`. |
| `mvn meak:native-run -Dmeak.port=9090` | Build and start the native executable. |
| `mvn meak:native-smoke-test` | Build, start, check HTTP on port 8098 and stop. The default probe is `/` for SPAs or `/hello` for HTTP services. |

Run `mvn verify` for JVM tests before building a native executable. Select GraalVM with `-Dmeak.graalVmHome=/path/to/graalvm` or `GRAALVM_HOME`. Pass extra options as one argument, for example `"-Dmeak.nativeImageArgs=-J-Xmx4g --parallelism=4"`.

Use the Initializr POM for the selected language. Kotlin runs `kotlin:kapt` and Groovy runs `gmavenplus:generateStubs` in `generate-sources`. MEAK reads these Java stubs during `process-sources`, so it can also validate an HTML-only change. Keep the default stub locations. For MapStruct in Kotlin include its processor on the kapt path. The test goal creates Java tests for Java and Kotlin and Groovy tests for Groovy. Existing Kotlin tests are preserved.

For an existing application, import the BOM to align MEAK versions. Declare the runtime and the test starter explicitly. Bind `meak:prepare` to generate component registries, validate even HTML-only edits and include templates under `src/main/java`. Keep your other compiler processors alongside `meak-apt`. This minimal POM uses Java 17 and SQL with H2. Configure `meak.sql.url` before using SQL. Initializr adds executable packaging and database settings.

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>example</groupId>
  <artifactId>demo</artifactId>
  <version>1.0</version>
  <properties>
    <meak.version>0.5.0-SNAPSHOT</meak.version>
    <maven.compiler.release>17</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>dev.meak</groupId><artifactId>meak-bom</artifactId>
        <version>${meak.version}</version><type>pom</type><scope>import</scope>
      </dependency>
    </dependencies>
  </dependencyManagement>
  <dependencies>
    <dependency><groupId>dev.meak</groupId><artifactId>meak-boot</artifactId></dependency>
    <dependency><groupId>dev.meak</groupId><artifactId>meak-sql</artifactId></dependency>
    <dependency><groupId>com.h2database</groupId><artifactId>h2</artifactId><version>2.2.224</version><scope>runtime</scope></dependency>
    <dependency><groupId>dev.meak</groupId><artifactId>meak-boot-starter-test</artifactId><scope>test</scope></dependency>
  </dependencies>
  <build>
    <plugins>
      <plugin>
        <groupId>dev.meak</groupId><artifactId>meak-maven-plugin</artifactId><version>${meak.version}</version>
        <executions><execution><goals><goal>prepare</goal></goals></execution></executions>
      </plugin>
      <plugin>
        <artifactId>maven-compiler-plugin</artifactId><version>3.14.1</version>
        <configuration>
          <parameters>true</parameters>
          <annotationProcessorPaths>
            <path><groupId>dev.meak</groupId><artifactId>meak-apt</artifactId><version>${meak.version}</version></path>
          </annotationProcessorPaths>
          <compilerArgs><arg>-Ameak.projectDir=${project.basedir}</arg></compilerArgs>
        </configuration>
      </plugin>
      <plugin><artifactId>maven-surefire-plugin</artifactId><version>3.5.4</version></plugin>
    </plugins>
  </build>
</project>
```

With Spring, replace `meak-boot` with `meak-spring`, add `spring-boot-starter-web`, import the matching `org.springframework.boot:spring-boot-dependencies` BOM and use `spring-boot-maven-plugin` for packaging. This keeps transitive Jackson dependencies compatible at startup.

## Builds Without The Plugin

MEAK can be used without the Gradle plugin, but then the build is explicit. You must add versions to MEAK dependencies
yourself and wire the parts that the plugin normally configures:

- the MEAK annotation processor
- copying HTML templates from `src/main/java` into runtime resources, if you use that layout
- MEAK test dependencies and JUnit Platform configuration
- executable MEAK Boot jar or run tasks, if you want plugin-like convenience

For normal JVM applications this is possible, just more verbose. It can be useful in builds that already have their own
strict build conventions.

For MEAK Boot Native, the Gradle plugin is the supported path. Native images need generated component catalogs, native
class catalogs, resource catalogs, reflection configuration, proxy configuration, and a generated native runner. Without
the plugin, all of that metadata would have to be produced and wired into `native-image` manually. That is intentionally
not documented as a normal user workflow.
