# MEAK

Build single-page applications in Java, Kotlin or Groovy with server-side controllers and HTML templates. MEAK handles navigation, form submission, validation feedback and partial updates. You can build the application with Gradle or Maven without npm, a separate frontend build or handwritten JavaScript.

**[Build your app with MEAK Initializr →](https://meak.dev/initializr/)** Choose your language, runtime and database, then download the project.

**Contents** · [Try it](#try-it) · [One interaction](#one-interaction) · [Why MEAK exists](#why-meak-exists) ·
[Choose a runtime](#choose-a-runtime) · [Develop with an assistant](#develop-with-an-assistant) ·
[Feature Index](#feature-index) · [User Documentation](#user-documentation) · [How-tos](#how-tos) ·
[Working Map](#working-map) · [Template Attribute Index](#template-attribute-index) ·
[Template Tag Index](#template-tag-index) · [Annotation Index](#annotation-index) ·
[Troubleshooting Index](#troubleshooting-index) · [Glossary](#glossary) · [Work on MEAK](#work-on-meak)

This README is the complete index of the public documentation. Search it with ⌘F or Ctrl+F.

## Releases

**Stable release [0.7.4](https://meak.dev/docs/releases/#v0.7.4)** · [Gradle Plugin Portal](https://plugins.gradle.org/plugin/dev.meak.plugin) · [Published user guide](https://meak.dev/docs/guide/)
The examples below use 0.7.4. The main branch contains work on 0.8.0, including features that have not yet shipped.

Read the [release notes](https://meak.dev/docs/releases/) and follow the [migration guide](https://meak.dev/docs/releases/migration.html) for each version you cross. The [changelog](CHANGELOG.md) also lists work in progress.

## Security

The [release dependency report](https://meak.dev/docs/security/dependencies.html) identifies the MEAK version, scan date and exact external runtime libraries checked against OSV. The release build checks transitive dependencies through both Gradle and Maven POM metadata. A matching advisory or incomplete check blocks packaging.

Check your application's resolved dependencies too. Only send fields the signed-in user may see. Enforce permissions on the server for every read and change. See the [security guide](docs/user/security.md).

## Try it

- [Build a workshop price calculator](https://meak.dev/docs/getting-started/quickstart.html) with the language and runtime of your choice. The tutorial includes a Gradle wrapper download and a MEAK integration test.
- [Follow the Spring Boot walkthrough](docs/user/quickstart.md) for forms, SQL and access control.
- [Troubleshoot common errors](docs/user/troubleshooting.md).
- [Read the user guide](docs/user/README.md) or look up a task, tag, annotation or error message in the [index below](#feature-index).

For a standalone Java application, add `build.gradle`. The plugin supplies the test starter and annotation processor.

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.7.4"
}

repositories { mavenCentral() }
dependencies { implementation "dev.meak:meak-boot" }
```

### Maven plugin setup

Use Maven 3.9.9+ with JDK 17 or 21. Create `pom.xml` in the application root. The BOM aligns MEAK versions. The plugin checks templates and the annotation processor generates the component registry.

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>example</groupId>
  <artifactId>demo</artifactId>
  <version>1.0</version>
  <properties>
    <meak.version>0.7.4</meak.version>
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

See the [Maven goals](docs/user/gradle-plugin.md#maven-plugin) for code generation and native builds or the [Spring Boot POM](docs/user/quickstart.md#maven-setup) for Spring applications.

## One interaction

For a new MEAK Boot project, add this entry point. Skip it if your application already has one.

`src/main/java/example/Application.java`

```java
package example;

import dev.meak.boot.MeakBootApplication;
import dev.meak.boot.MeakBootRunner;

@MeakBootApplication
public class Application {
    public static void main(String[] args) {
        MeakBootRunner.run(Application.class, args);
    }
}
```

Place the page and its template in the same package, here `example`. A request supplies the seat count. The controller keeps no shared visitor state.

`src/main/java/example/WorkshopPage.java`

```java
package example;

import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.WelcomePage;

@WelcomePage
@Page("/workshop.html")
class WorkshopPage {
    @ModelData("price")
    String prompt() {
        return "Choose your seats";
    }

    @Action("quote")
    @ModelData("price")
    String quote(@ActionParameter("seats") int seats) {
        int rate = seats >= 4 ? 20 : 25;
        return "Total €" + seats * rate;
    }
}
```

`src/main/java/example/WorkshopPage.html`

```html
<!doctype html>
<html lang="en" xmlns:m="https://meak.dev/xsd">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Workshop tickets</title>
  <style>
    body { font: 18px/1.5 system-ui; background: #eef2f7; color: #122344; }
    main { max-width: 28rem; margin: 10vh auto; background: white;
           padding: 2rem; border-radius: 1rem; }
    button { font: inherit; background: #122344; color: white; border: 0;
             padding: .6rem 1rem; margin: .2rem; border-radius: .4rem; cursor: pointer; }
    button:hover { background: #a5212d; }
    output { font-size: 1.4rem; font-weight: bold; color: #a5212d; }
  </style>
</head>
<body>
  <main>
    <h1>Workshop tickets</h1>
    <p>€25 per seat. Groups of four or more pay €20 per seat.</p>
    <button id="solo" m:action="quote"><m:parameter name="seats" value="1"/>1 seat</button>
    <button id="pair" m:action="quote"><m:parameter name="seats" value="2"/>2 seats</button>
    <button id="team" m:action="quote"><m:parameter name="seats" value="4"/>4 seats</button>
    <p><output id="total" aria-live="polite">${price}</output></p>
  </main>
</body>
</html>
```

**Gradle**

```sh
./gradlew meakValidate test
./gradlew meakRun
```

**Maven**

```sh
mvn verify
mvn meak:run
```

For Spring Boot, use `./gradlew bootRun` or `mvn spring-boot:run`. Open [/workshop.html](http://localhost:8080/workshop.html). Four seats cost €80 and two cost €50.

## Why MEAK Exists

Many web applications end up with the same split:

- Java, Groovy, or Kotlin backend controllers
- REST endpoints and DTOs
- JavaScript or TypeScript API clients
- frontend state management
- duplicated validation and navigation rules

MEAK removes most of that coordination layer. You build a feature as a vertical slice: one controller and one HTML
template define a working interactive page.

That vertical-slice model also fits [Microfrontend Architecture](docs/user/advanced/microfrontend-architecture.md). A
service can own not only its business logic, but also the page or frontlet that presents it, while MEAK composes those
pieces into one browser application.

The [Gradle plugin](docs/user/gradle-plugin.md) and the [Maven plugin](docs/user/gradle-plugin.md#maven-plugin) support
that workflow. They generate starter templates, feature packages and integration tests, run MEAK-specific validation
for local builds or CI, and build or run standalone MEAK Boot applications, including native executables.

Optional persistence modules keep data access in the same lightweight style. `meak-sql` provides JDBC repositories,
transactions and DDL change sets. `meak-mongodb` provides MongoDB document repositories and change-stream callbacks for
event-driven UI refreshes.

The SQL DDL API is part of that model. Instead of hiding schema changes behind an ORM session, applications declare
explicit, ordered Java change sets with `@ChangeSet`, `@Change` and `DDL`.
MEAK renders them for H2, MariaDB, MySQL, PostgreSQL, Oracle and Microsoft SQL Server, chosen from the active
connection, and records executed changes in the database. See [DDL change sets](docs/user/sql.md#ddl-builder-and-change-sets).

## Choose a runtime

Use [MEAK Boot](docs/user/runtime-and-dependencies.md) for standalone dependency injection and interface-based advice. It supports third-party libraries and factory methods. For [native images](docs/user/cloud-native.md), use Java or Kotlin. Use Spring Boot to keep an existing Spring application context or take advantage of Spring starters.

Larger applications can group controllers, templates, services and repositories by feature. Use [frontlets](docs/user/core-model.md#frontlets) for independent regions, [modals](docs/user/modals.md) for dialogs and [microfrontends](docs/user/advanced/microfrontend-architecture.md) for independently served features.

## Schedule background jobs

In MEAK Boot, add `@Scheduled` to a parameterless `void` method on a component.
Use `fixedDelay` or `fixedRate` with an explicit `timeUnit` for intervals.

`@Scheduled(at = "*:15")` runs once an hour at 15 minutes past.
`@Scheduled(cron = "0 0 9 * * MON-FRI", zone = "Europe/Berlin")` runs Monday through Friday at 09:00 Berlin time.
Cron requires six fields, starting with seconds. See [scheduled jobs and time zones](docs/user/scheduled-jobs.md).

## Develop with an assistant

Share [llms.txt](https://meak.dev/llms.txt) with your assistant. The [AI guide](https://meak.dev/docs/ai/) covers the project generator, MCP and the optional UI skill.

Use `meak_search` for both examples and [troubleshooting](docs/user/troubleshooting.md). Try `open a dialog` for a worked example or `No modal parameter found for key id` for a specific error. Remove secrets and personal data before sending diagnostics. Use `meak_api` for the exact `@Modal` signature.

Connect the MCP server at `https://meak.dev/mcp` or use the same tools over REST, for example
`POST https://meak.dev/search` with `{"query":"open a dialog"}`.

## Feature Index

- [Pages, model data, actions, shared values, frontlets, frontlet containers, and includes](docs/user/core-model.md)
- [Template expressions, property and index access, operators, conditions, iteration, built-in EL functions, and formatting helpers](docs/user/templates.md)
- [MEAK tags and attributes for navigation, actions, drag and drop, modals, frontlets, forms, validation messages, dynamic classes, client state, and raw content](docs/user/tags-and-attributes.md)
- [Navigation responses for pages, frontlets, modals, deep links, action buttons, action links, and form actions](docs/user/navigation.md)
- [Navigate to another page after an action with `PageResponse`](docs/user/howtos.md#navigate-to-another-page-after-an-action)
- [Routers for server-side navigation decisions before a page, frontlet, or modal is selected](docs/user/routers.md)
- [Request lifecycle: what loads, refreshes and runs for a page, an action and a refresh event](docs/user/request-lifecycle.md)
- [Forms, validation, nested objects, lists, type conversion, custom formatters, validation highlighting, and validation messages](docs/user/forms-and-validation.md)
- [Translated labels and validation messages](docs/user/forms-and-validation.md#translate-validation-messages)
- [File uploads with `@Upload`](docs/user/forms-and-validation.md#file-uploads)
- [Modal dialogs with their own controller, template, model data, form data, actions, validation, and parent reload behavior](docs/user/modals.md)
- [Drag and drop actions with integration-test support](docs/user/drag-and-drop.md)
- [Refresh and push events for already open pages and frontlets, including targeted client updates](docs/user/events.md)
- [Client state with localStorage, sessionStorage, clientState, and storage bindings](docs/user/annotations.md#browser-storage-parameters)
- [Scheduled jobs with fixed intervals, clock times and six-field cron](docs/user/scheduled-jobs.md)
- [SQL repositories, entity mapping, relations, CRUD, explicit SQL, DDL change sets, transactions, save/delete cascades, functions, and stored procedures](docs/user/sql.md)
- [MongoDB document repositories, JSON queries, document mapping, and change streams](docs/user/mongodb.md)
- [Which MEAK modules to declare for each runtime, database and login option](docs/user/dependency-matrix.md)
- [Security with local authentication, roles, ownership checks, template visibility, TOTP, external OpenID Connect providers, MEAK as IDP, and distributed SSO](docs/user/security.md)
- [Plain HTTP endpoints and standalone HTTP services for external clients](docs/user/annotations.md#plain-http-endpoint-annotations)
- [Microfrontend Architecture for distributed MEAK applications](docs/user/advanced/microfrontend-architecture.md)
- [Groovy 4+ support for controllers and forms](docs/user/groovy.md)
- [Kotlin support for controllers, forms, and native executables](docs/user/kotlin.md)
- [Gradle and Maven tools for template generation, feature packages, test generation, validation, runnable jars, and local runs](docs/user/gradle-plugin.md)
- [Cloud Native deployment with MEAK Boot Native, GraalVM native-image, and native database modules](docs/user/cloud-native.md)
- [Integration tests, generated tests, E2E tests, and the integration-test browser model](docs/user/examples-and-tests.md)
- [Custom JavaScript extensions, custom EL functions, global browser behavior, and form submission from JavaScript](docs/user/advanced/custom-javascript.md)
- [Custom proxies for generated clients, repositories, and infrastructure extensions](docs/user/advanced/custom-proxies.md)
- [MEAK Theme for generated standard pages, forms, navigation, dashboards, panels, messages, and basic layout](docs/user/advanced/theme.md)
- [Troubleshooting documented error messages](docs/user/troubleshooting.md)

## User Documentation

Start with the [workshop calculator](https://meak.dev/docs/getting-started/quickstart.html) or the
[Spring walkthrough](docs/user/quickstart.md). [Framework capabilities](docs/user/capabilities.md) summarizes what MEAK
covers.

### Core Documentation

- [Quickstart](docs/user/quickstart.md)
- [Runtime and dependency model](docs/user/runtime-and-dependencies.md)
- [Dependency matrix](docs/user/dependency-matrix.md)
- [MEAK Boot Native and cloud-native native-image builds](docs/user/cloud-native.md)
- [Gradle plugin, Maven plugin and tools](docs/user/gradle-plugin.md)
- [Groovy support](docs/user/groovy.md)
- [Kotlin support](docs/user/kotlin.md)
- [Template location and mapping](docs/user/template-location-and-mapping.md)
- [Core model](docs/user/core-model.md)
- [Annotation reference](docs/user/annotations.md)
- [Template syntax](docs/user/templates.md)
- [Tags and attributes](docs/user/tags-and-attributes.md)
- [Request lifecycle](docs/user/request-lifecycle.md)
- [Navigation and responses](docs/user/navigation.md)
- [Routers](docs/user/routers.md)
- [Forms and validation](docs/user/forms-and-validation.md)
- [Modals](docs/user/modals.md)
- [SQL repositories and DDL change sets](docs/user/sql.md)
- [MongoDB](docs/user/mongodb.md)
- [Drag and drop](docs/user/drag-and-drop.md)
- [Events](docs/user/events.md)
- [Scheduled jobs, clock times and cron](docs/user/scheduled-jobs.md)
- [Security](docs/user/security.md)
- [Examples and tests](docs/user/examples-and-tests.md)
- [How-tos by task](docs/user/howtos.md)
- [Troubleshooting](docs/user/troubleshooting.md)
- [Glossary](docs/user/glossary.md)

### Advanced Documentation

- [Microfrontend Architecture and distributed mode](docs/user/advanced/microfrontend-architecture.md)
- [Reusable web artifacts with replaceable templates](docs/user/advanced/reusable-web-artifacts.md)
- [Aspects and interface advice](docs/user/advanced/aspects.md), including the native-image-friendly AOP model
- [Custom proxies](docs/user/advanced/custom-proxies.md)
- [Explicit SQL transactions](docs/user/advanced/sql-transactions.md)
- [Custom JavaScript and custom EL functions](docs/user/advanced/custom-javascript.md)
- [Integration-test browser model](docs/user/advanced/integration-test-browser.md)
- [MEAK theme](docs/user/advanced/theme.md)

### Releases And Security

- [Release notes](https://meak.dev/docs/releases/)
- [Migration guide](https://meak.dev/docs/releases/migration.html)
- [Changelog](CHANGELOG.md)
- [Release dependency report](https://meak.dev/docs/security/dependencies.html)

## How-tos

Every task from the [how-to guide](docs/user/howtos.md), grouped as there.

### Pages and components

- [Embed a frontlet from another application](docs/user/howtos.md#embed-a-frontlet-from-another-application)
- [Add a page](docs/user/howtos.md#add-a-page)
- [Link to a record by ID](docs/user/howtos.md#link-to-a-record-by-id)
- [Reuse a header](docs/user/howtos.md#reuse-a-header)
- [Update part of a page](docs/user/howtos.md#update-part-of-a-page)
- [Render a list](docs/user/howtos.md#render-a-list)

### Forms and validation

- [Submit a form](docs/user/howtos.md#submit-a-form)
- [Save and stay on the same page](docs/user/howtos.md#save-and-stay-on-the-same-page)
- [Navigate to another page after an action](docs/user/howtos.md#navigate-to-another-page-after-an-action)
- [Form changes disappear after an action](docs/user/howtos.md#form-changes-disappear-after-an-action)
- [Add two submit buttons](docs/user/howtos.md#add-two-submit-buttons)
- [Validate an email address](docs/user/howtos.md#validate-an-email-address)
- [Add a custom validator](docs/user/howtos.md#add-a-custom-validator)

### Dialogs, actions and updates

- [Open a dialog](docs/user/howtos.md#open-a-dialog)
- [Open a dialog from Java](docs/user/howtos.md#open-a-dialog-from-java)
- [Refresh the list after saving a dialog](docs/user/howtos.md#refresh-the-list-after-saving-a-dialog)
- [Confirm a deletion](docs/user/howtos.md#confirm-a-deletion)
- [Refresh other browsers](docs/user/howtos.md#refresh-other-browsers)
- [Restrict an action to a role](docs/user/howtos.md#restrict-an-action-to-a-role)

### Background jobs

- [Schedule a background job](docs/user/howtos.md#schedule-a-background-job)

### Authentication

- [Keep users signed in across restarts](docs/user/howtos.md#keep-users-signed-in-across-restarts)

### HTTP services

- [Download a file](docs/user/howtos.md#download-a-file)
- [Validate a postal code and recipient list](docs/user/howtos.md#validate-a-postal-code-and-recipient-list)
- [Read HTTP parameters and set a response header](docs/user/howtos.md#read-http-parameters-and-set-a-response-header)
- [Replace and remove an HTTP resource](docs/user/howtos.md#replace-and-remove-an-http-resource)
- [Build an HTTP service](docs/user/howtos.md#build-an-http-service)

### Data and persistence

- [Extend generated CRUD with ownership and workflow](docs/user/howtos.md#extend-generated-crud-with-ownership-and-workflow)
- [Generate a CRUD package](docs/user/howtos.md#generate-a-crud-package)
- [Map existing SQL columns and JSON values](docs/user/howtos.md#map-existing-sql-columns-and-json-values)
- [Add a custom SQL query](docs/user/howtos.md#add-a-custom-sql-query)
- [Add a custom MongoDB query](docs/user/howtos.md#add-a-custom-mongodb-query)
- [Add a foreign key across change sets](docs/user/howtos.md#add-a-foreign-key-across-change-sets)
- [Add a database column](docs/user/howtos.md#add-a-database-column)

### Testing and running

- [Generate a page test](docs/user/howtos.md#generate-a-page-test)
- [Capture a service argument in a test](docs/user/howtos.md#capture-a-service-argument-in-a-test)
- [Replace a service with a mock](docs/user/howtos.md#replace-a-service-with-a-mock)
- [Test a dialog](docs/user/howtos.md#test-a-dialog)
- [Change the application port](docs/user/howtos.md#change-the-application-port)
- [Build a native executable](docs/user/howtos.md#build-a-native-executable)

### Change an existing query

- [Filter a list by status](docs/user/howtos.md#filter-a-list-by-status)
- [Test a filter against SQL](docs/user/howtos.md#test-a-filter-against-sql)
- [Combine search and sorting](docs/user/howtos.md#combine-search-and-sorting)
- [Page through SQL results](docs/user/howtos.md#page-through-sql-results)
- [Update a status conditionally](docs/user/howtos.md#update-a-status-conditionally)
- [Roll back a multi-step save](docs/user/howtos.md#roll-back-a-multi-step-save)
- [Filter MongoDB by date range](docs/user/howtos.md#filter-mongodb-by-date-range)

### Accounts and authorization

- [Create a local user](docs/user/howtos.md#create-a-local-user)
- [Set the first local password](docs/user/howtos.md#set-the-first-local-password)
- [Change a local password](docs/user/howtos.md#change-a-local-password)
- [Separate public registration from approval](docs/user/howtos.md#separate-public-registration-from-approval)
- [Test a protected page](docs/user/howtos.md#test-a-protected-page)

### Adapt an existing form

- [Translate a form label](docs/user/howtos.md#translate-a-form-label)
- [Validate dependent form fields](docs/user/howtos.md#validate-dependent-form-fields)
- [Limit the number of submitted items](docs/user/howtos.md#limit-the-number-of-submitted-items)

### Change existing screens and services

- [Move an editor into a modal](docs/user/howtos.md#move-an-editor-into-a-modal)
- [Extract a live list into a frontlet](docs/user/howtos.md#extract-a-live-list-into-a-frontlet)
- [Notify one signed-in user](docs/user/howtos.md#notify-one-signed-in-user)
- [Test that a failed save sends no event](docs/user/howtos.md#test-that-a-failed-save-sends-no-event)
- [Move business rules into a service](docs/user/howtos.md#move-business-rules-into-a-service)

## Troubleshooting Index

Each documented error message as MEAK reports it. Placeholders such as `{key}` stand for your own names.

- [`No frontlet parameter found for key {key}`](docs/user/troubleshooting.md#no-frontlet-parameter-found-for-key-key)
- [`Unknown MEAK attribute {name} on <{tag}>`](docs/user/troubleshooting.md#unknown-meak-attribute-name-on-tag)
- [`Duplicate key {name}`](docs/user/troubleshooting.md#duplicate-key-name)
- [`No modal parameter found for key {key}`](docs/user/troubleshooting.md#no-modal-parameter-found-for-key-key)
- [`No action parameter found for key {key}`](docs/user/troubleshooting.md#no-action-parameter-found-for-key-key)
- [`No path variable found for key {key}`](docs/user/troubleshooting.md#no-path-variable-found-for-key-key)
- [`Duplicate frontlet ID '{id}' on {first} and {second}`](docs/user/troubleshooting.md#duplicate-frontlet-id-id-on-first-and-second)
- [`No action-method found for action {action} in controller {controller}`](docs/user/troubleshooting.md#no-action-method-found-for-action-action-in-controller-controller)
- [`@FormData method must not return null for key: {key}`](docs/user/troubleshooting.md#formdata-method-must-not-return-null-for-key-key)
- [`Frontlet not found: {id}`](docs/user/troubleshooting.md#frontlet-not-found-id)
- [`Page not found: {path}`](docs/user/troubleshooting.md#page-not-found-path)
- [`No form data found for key {key}`](docs/user/troubleshooting.md#no-form-data-found-for-key-key)
- [`no parent form-handler for {element}`](docs/user/troubleshooting.md#no-parent-form-handler-for-element)
- [`m:form requires binding.`](docs/user/troubleshooting.md#m-form-requires-binding)
- [`m:repeat must use var:array syntax.`](docs/user/troubleshooting.md#m-repeat-must-use-var-array-syntax)
- [`m:foreach must use var:array syntax.`](docs/user/troubleshooting.md#m-foreach-must-use-var-array-syntax)
- [`m:default-frontlet requires m:frontlet-container on the same element.`](docs/user/troubleshooting.md#m-default-frontlet-requires-m-frontlet-container-on-the-same-element)
- [`Template uses "{name}", but no @ModelData with that name exists on {controller}.`](docs/user/troubleshooting.md#template-uses-name-but-no-modeldata-with-that-name-exists-on-controller)
- [`Template binds "{name}", but no @ModelData or @FormData with that name exists on {controller}.`](docs/user/troubleshooting.md#template-binds-name-but-no-modeldata-or-formdata-with-that-name-exists-on-controller)
- [`Template binds field "{field}" on @FormData "{key}", but that field does not exist on the form object.`](docs/user/troubleshooting.md#template-binds-field-field-on-formdata-key-but-that-field-does-not-exist-on-the-form-object)
- [`Cannot inject {field}: expected one bean, found {count}.`](docs/user/troubleshooting.md#cannot-inject-field-expected-one-bean-found-count)
- [`Singleton of type {type} not found`](docs/user/troubleshooting.md#singleton-of-type-type-not-found)
- [`Duplicate ChangeSet id '{id}' on {first} and {second}`](docs/user/troubleshooting.md#duplicate-changeset-id-id-on-first-and-second)
- [`Duplicate @Change id '{id}' in {type}`](docs/user/troubleshooting.md#duplicate-change-id-id-in-type)
- [`ChangeSet '{id}' depends on missing ChangeSet '{required}'`](docs/user/troubleshooting.md#changeset-id-depends-on-missing-changeset-required)
- [`Cyclic ChangeSet dependency: {path}`](docs/user/troubleshooting.md#cyclic-changeset-dependency-path)
- [`Executed DDL changes no longer exist: {changes}`](docs/user/troubleshooting.md#executed-ddl-changes-no-longer-exist-changes)
- [`No SQL repository handler for method {method}`](docs/user/troubleshooting.md#no-sql-repository-handler-for-method-method)
- [`No Mongo repository handler for method {method}`](docs/user/troubleshooting.md#no-mongo-repository-handler-for-method-method)
- [`No Mongo id property on {type}`](docs/user/troubleshooting.md#no-mongo-id-property-on-type)
- [`Expected one @MeakBootApplication or @SpringBootApplication in a named package.`](docs/user/troubleshooting.md#expected-one-meakbootapplication-or-springbootapplication-in-a-named-package)
- [`Choose one persistence family: a MEAK SQL module (e.g. dev.meak:meak-postgresql or dev.meak:meak-sql) or dev.meak:meak-mongodb.`](docs/user/troubleshooting.md#choose-one-persistence-family-a-meak-sql-module-e-g-dev-meak-meak-postgresql-or-dev-meak-meak-sql-or-dev-meak-meak-mongodb)
- [`cannot find -lz`](docs/user/troubleshooting.md#cannot-find-lz)
- [`Could not create all beans`](docs/user/troubleshooting.md#could-not-create-all-beans)
- [`Failed to decode URL parameter '{key}' with value 'null'`](docs/user/troubleshooting.md#failed-to-decode-url-parameter-key-with-value-null)
- [`TestEventConnector failed for update-event key`](docs/user/troubleshooting.md#testeventconnector-failed-for-update-event-key)
- [`Unexpected token c in JSON at position 1`](docs/user/troubleshooting.md#unexpected-token-c-in-json-at-position-1)
- [`Field message missing after an action`](docs/user/troubleshooting.md#field-message-missing-after-an-action)
- [`IntegrationTestContext cannot load remote MEAK configuration`](docs/user/troubleshooting.md#integrationtestcontext-cannot-load-remote-meak-configuration)
- [`GET /meak/distributed/hosts returns 404`](docs/user/troubleshooting.md#get-meak-distributed-hosts-returns-404)

## Glossary

- [Standalone](docs/user/glossary.md#standalone)
- [Page](docs/user/glossary.md#page)
- [Frontlet](docs/user/glossary.md#frontlet)
- [Include](docs/user/glossary.md#include)
- [Modal](docs/user/glossary.md#modal)
- [Model data](docs/user/glossary.md#model-data)
- [Form data and binding](docs/user/glossary.md#form-data-and-binding)
- [Action](docs/user/glossary.md#action)
- [Parameters](docs/user/glossary.md#parameters)
- [Refresh event](docs/user/glossary.md#refresh-event)
- [Repository](docs/user/glossary.md#repository)
- [Change set](docs/user/glossary.md#change-set)
- [Application context](docs/user/glossary.md#application-context)

## Working Map

Every public topic with the chapter that explains it. Use your browser's search (⌘F or Ctrl+F) to find a symbol, tag or
attribute.

### Application Structure

- [Runtime choices and dependencies](docs/user/runtime-and-dependencies.md)
- [Cloud Native and native images](docs/user/cloud-native.md)
- [MEAK Boot applications with `@MeakBootApplication`](docs/user/annotations.md#class-annotations)
- [Spring Boot integration](docs/user/runtime-and-dependencies.md#runtime-choice)
- [Groovy 4+ controllers and forms](docs/user/groovy.md)
- [Kotlin controllers, forms, and native executables](docs/user/kotlin.md)
- [Template location, `@HtmlFile`, `@DefaultHtmlFile`, generated templates, generated tests](docs/user/template-location-and-mapping.md)
- [Static resources](docs/user/runtime-and-dependencies.md#static-resources)
- [Reusable web artifacts with replaceable templates](docs/user/advanced/reusable-web-artifacts.md)
- [Microfrontend Architecture and distributed mode](docs/user/advanced/microfrontend-architecture.md)

### Pages, Components, And UI Composition

- [Pages with `@Page` and `@WelcomePage`](docs/user/core-model.md#pages)
- [Frontlets with `@Frontlet`](docs/user/core-model.md#frontlets)
- [Frontlet containers](docs/user/core-model.md#frontlet-containers)
- [Includes with `@Include`](docs/user/core-model.md#includes)
- [Modals with `@Modal`](docs/user/modals.md)
- [Routers with `@Router` and `@Route`](docs/user/routers.md)
- [Page and frontlet titles with `@Title`](docs/user/annotations.md#method-annotations)

### Controller Data And Actions

- [Model data with `@ModelData`](docs/user/core-model.md#model-data)
- [Form data with `@FormData`](docs/user/forms-and-validation.md#basic-form-binding)
- [Actions with `@Action`](docs/user/core-model.md#actions)
- [Action results as model data with `@Action` plus `@ModelData`](docs/user/annotations.md#action-results-as-model-data)
- [Shared values with `@SharedValue`](docs/user/annotations.md#shared-values)
- [Path variables with `@PathVariable`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [Query parameters with `@QueryParameter`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [Action parameters with `@ActionParameter`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [Frontlet parameters with `@FrontletParameter`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [Modal parameters with `@ModalParameter`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [Client id with `@ClientId`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [User id with `@UserId`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [Current user context with `UserContext`](docs/user/annotations.md#parameter-field-and-record-component-annotations)

### Navigation And Responses

- [Page links and `m:page`](docs/user/navigation.md#page-links)
- [Action links, buttons, and `m:action`](docs/user/navigation.md#action-links-and-buttons)
- [Form actions and validation-aware submit behavior](docs/user/navigation.md#form-actions)
- [Returning page classes](docs/user/navigation.md#return-a-page-class)
- [Returning `PageResponse`](docs/user/navigation.md#return-pageresponse)
- [Navigate to another page after an action](docs/user/howtos.md#navigate-to-another-page-after-an-action)
- [Returning `PageUrlResponse`](docs/user/navigation.md#return-pageurlresponse)
- [Frontlet navigation and `FrontletResponse`](docs/user/navigation.md#frontlet-navigation)
- [Writing browser store data from responses](docs/user/navigation.md#store-data-on-responses)
- [Returning `ModalResponse`](docs/user/navigation.md#return-modalresponse)
- [Deep linking](docs/user/navigation.md#deep-linking)
- [`void` actions and automatic refresh](docs/user/navigation.md#void-actions)

### Templates, Tags, And Attributes

- [Expression language](docs/user/templates.md#expression-language)
- [Property and index access](docs/user/templates.md#property-and-index-access)
- [Operators and conditions](docs/user/templates.md#operators-and-conditions)
- [Built-in EL functions](docs/user/templates.md#built-in-el-functions)
- [Formatting helpers such as `formatDate`, `formatDateTime`, and `formatTime`](docs/user/templates.md#built-in-el-functions)
- [Iteration with `m:foreach`, `m:repeat`, and `<m:foreach>`](docs/user/templates.md#iteration)
- [Conditions with `m:if` and `<m:if>`](docs/user/templates.md#conditions)
- [MEAK navigation tags and attributes](docs/user/tags-and-attributes.md#page-navigation)
- [MEAK action tags and attributes](docs/user/tags-and-attributes.md#actions)
- [Drag and drop attributes `m:drag` and `m:drop`](docs/user/tags-and-attributes.md#drag-and-drop-actions)
- [Modal tag and attribute syntax](docs/user/tags-and-attributes.md#modals)
- [Frontlet tag and attribute syntax](docs/user/tags-and-attributes.md#frontlets)
- [Includes](docs/user/tags-and-attributes.md#includes)
- [Forms](docs/user/tags-and-attributes.md#forms)
- [Validation message tags and attributes](docs/user/tags-and-attributes.md#validation-messages)
- [Error highlighting with `m:error-class` and `m:error-style`](docs/user/tags-and-attributes.md#validation-messages)
- [Selection styling with `m:selection-class` and `m:selection-group`](docs/user/tags-and-attributes.md#dynamic-classes)
- [Client state and storage bindings](docs/user/tags-and-attributes.md#client-state)
- [Raw trusted content with `m:raw`](docs/user/tags-and-attributes.md#raw-content)

### Template Attribute Index

- [`m:src`](docs/user/tags-and-attributes.md#tags-and-attributes)
- [`m:if`](docs/user/tags-and-attributes.md#conditions)
- [`m:foreach`](docs/user/tags-and-attributes.md#iteration)
- [`m:repeat`](docs/user/tags-and-attributes.md#iteration)
- [`m:page`](docs/user/tags-and-attributes.md#page-navigation)
- [`m:onchange-action`](docs/user/tags-and-attributes.md#forms)
- [`m:action`](docs/user/tags-and-attributes.md#actions)
- [`m:drag`](docs/user/tags-and-attributes.md#drag-and-drop-actions)
- [`m:drop`](docs/user/tags-and-attributes.md#drag-and-drop-actions)
- [`m:logout`](docs/user/security.md#sign-out-of-the-current-browser)
- [`m:modal`](docs/user/tags-and-attributes.md#modals)
- [`m:frontlet-container`](docs/user/tags-and-attributes.md#frontlets)
- [`m:default-frontlet`](docs/user/tags-and-attributes.md#frontlets)
- [`m:scroll-to-top`](docs/user/tags-and-attributes.md#frontlets)
- [`m:frontlet`](docs/user/tags-and-attributes.md#frontlets)
- [`m:target-container`](docs/user/tags-and-attributes.md#frontlets)
- [`m:include`](docs/user/tags-and-attributes.md#includes)
- [`m:binding`](docs/user/tags-and-attributes.md#forms)
- [`m:message-for`](docs/user/tags-and-attributes.md#validation-messages)
- [`m:error-class`](docs/user/tags-and-attributes.md#validation-messages)
- [`m:error-binding`](docs/user/tags-and-attributes.md#validation-messages)
- [`m:error-style`](docs/user/tags-and-attributes.md#validation-messages)
- [`m:selection-group`](docs/user/tags-and-attributes.md#dynamic-classes)
- [`selection-group`](docs/user/tags-and-attributes.md#dynamic-classes)
- [`m:selection-class`](docs/user/tags-and-attributes.md#dynamic-classes)
- [`selection-class`](docs/user/tags-and-attributes.md#dynamic-classes)
- [`m:storage-binding`](docs/user/tags-and-attributes.md#client-state)

### Template Tag Index

- [`<m:if>`](docs/user/tags-and-attributes.md#conditions)
- [`<m:foreach>`](docs/user/tags-and-attributes.md#iteration)
- [`<m:a>`](docs/user/tags-and-attributes.md#page-navigation)
- [`<m:button>`](docs/user/tags-and-attributes.md#page-navigation)
- [`<m:action>`](docs/user/tags-and-attributes.md#actions)
- [`<m:parameter>`](docs/user/tags-and-attributes.md#actions)
- [`<m:frontlet-container>`](docs/user/tags-and-attributes.md#frontlets)
- [`<m:frontlet>`](docs/user/tags-and-attributes.md#frontlets)
- [`<m:include>`](docs/user/tags-and-attributes.md#includes)
- [`<m:form>`](docs/user/tags-and-attributes.md#forms)
- [`<m:input>`](docs/user/tags-and-attributes.md#forms)
- [`<m:textarea>`](docs/user/tags-and-attributes.md#forms)
- [`<m:select>`](docs/user/tags-and-attributes.md#forms)
- [`<m:checkbox>`](docs/user/tags-and-attributes.md#forms)
- [`<m:radio>`](docs/user/tags-and-attributes.md#forms)
- [`<m:submit>`](docs/user/tags-and-attributes.md#forms)
- [`<m:message>`](docs/user/tags-and-attributes.md#validation-messages)
- [`<m:global-messages>`](docs/user/tags-and-attributes.md#validation-messages)
- [`<m:storage-binding>`](docs/user/tags-and-attributes.md#client-state)
- [`<m:template>`](docs/user/core-model.md#when-to-use-a-frontlet)
- [`<m:raw>`](docs/user/tags-and-attributes.md#raw-content)

### Forms, Validation, And Formatting

- [Basic form binding](docs/user/forms-and-validation.md#basic-form-binding)
- [Multiple submit actions](docs/user/forms-and-validation.md#multiple-submit-actions)
- [Nested objects and lists](docs/user/forms-and-validation.md#nested-objects-and-lists)
- [File uploads with `@Upload`](docs/user/forms-and-validation.md#file-uploads)
- [Type conversion](docs/user/forms-and-validation.md#type-conversion)
- [Custom formatters with `@UseFormatter`](docs/user/forms-and-validation.md#custom-formatters)
- [Validation annotations `@Mandatory`, `@AllElementsMandatory`, `@EMail`, `@MinLength`, `@MaxLength`, `@RegExpr`, `@Validate`, `@LabelKey`, `@NullAllowed`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [Validation messages, global messages, and field messages](docs/user/forms-and-validation.md)
- [Validation highlighting](docs/user/tags-and-attributes.md#validation-messages)

### Events, Push, And Client Refresh

- [Refresh events](docs/user/events.md)
- [Server-triggered refresh events](docs/user/request-lifecycle.md#server-triggered-refresh-events)
- [`@RefreshOnUpdateEvents`](docs/user/annotations.md#class-annotations)
- [`RefreshEventPublisher`](docs/user/events.md)
- [Publishing to all clients](docs/user/events.md)
- [Publishing to one client](docs/user/events.md)
- [Visible page and frontlet refresh behavior](docs/user/events.md)
- [Scheduled jobs with `@Scheduled`](docs/user/scheduled-jobs.md)
- [Run a job at a specific time or on a cron schedule](docs/user/howtos.md#schedule-a-background-job)

### Client State

- [`@LocalStorage`](docs/user/annotations.md#browser-storage-parameters)
- [`@SessionStorage`](docs/user/annotations.md#browser-storage-parameters)
- [`@ClientState`](docs/user/annotations.md#browser-storage-parameters)
- [`localStorage(...)`, `sessionStorage(...)`, and `clientState(...)` on response objects](docs/user/navigation.md#store-data-on-responses)
- [Storage bindings in templates](docs/user/tags-and-attributes.md#client-state)
- [Integration-test browser storage](docs/user/advanced/integration-test-browser.md#storage)

### Persistence

- [SQL overview](docs/user/sql.md)
- [SQL DDL builder and change sets](docs/user/sql.md#ddl-builder-and-change-sets)
- [Change column nullability and enforce uniqueness for active rows](docs/user/sql.md#column-nullability-and-conditional-unique-indexes)
- [SQL `DDL`](docs/user/sql.md#ddl-builder-and-change-sets)
- [SQL `@ChangeSet`](docs/user/sql.md#ddl-builder-and-change-sets)
- [SQL `@Change`](docs/user/sql.md#ddl-builder-and-change-sets)
- [SQL `@Entity`](docs/user/sql.md#entity-mapping)
- [SQL `@Column`](docs/user/sql.md#entity-mapping)
- [SQL `@Ignore`](docs/user/sql.md#entity-mapping)
- [SQL `@JsonColumn`](docs/user/sql.md#entity-mapping)
- [SQL `@NoColumn`](docs/user/sql.md#entity-mapping)
- [SQL `@OptionalColumn`](docs/user/sql.md#entity-mapping)
- [SQL `@Repository`](docs/user/sql.md#repositories)
- [SQL `@Param`](docs/user/sql.md#select)
- [SQL `@Select`](docs/user/sql.md#select)
- [SQL `@Insert`](docs/user/sql.md#insert-and-update)
- [SQL `@Update`](docs/user/sql.md#insert-and-update)
- [SQL `@Save`](docs/user/sql.md#save)
- [SQL `@Delete`](docs/user/sql.md#delete)
- [SQL `@Transactional`](docs/user/sql.md#transactions)
- [SQL `@Function`](docs/user/sql.md#functions-and-stored-procedures)
- [SQL `@StoredProcedure`](docs/user/sql.md#functions-and-stored-procedures)
- [MongoDB overview](docs/user/mongodb.md)
- [MongoDB `@MongoDocument`](docs/user/mongodb.md#documents)
- [MongoDB `@MongoId`](docs/user/mongodb.md#documents)
- [MongoDB `@MongoField`](docs/user/mongodb.md#documents)
- [MongoDB `@MongoIgnore`](docs/user/mongodb.md#documents)
- [MongoDB `@MongoRepository`](docs/user/mongodb.md#repositories)
- [MongoDB `@MongoQuery`](docs/user/mongodb.md#repositories)
- [MongoDB `@MongoWatch`](docs/user/mongodb.md#change-streams)

### Security

- [Local authentication](docs/user/security.md#local-authentication)
- [`@Authenticated`](docs/user/security.md#page-and-action-roles)
- [`@Roles`](docs/user/security.md#page-and-action-roles)
- [`@OwnedBy`](docs/user/security.md#ownership-checks)
- [Role-based template visibility](docs/user/security.md#role-based-visibility-in-templates)
- [DTO roles](docs/user/security.md#dto-roles)
- [Custom login template](docs/user/security.md#custom-login-template)
- [External OpenID Connect providers](docs/user/security.md#external-idp)
- [Keycloak](docs/user/security.md#keycloak)
- [Google](docs/user/security.md#google)
- [MEAK as an OpenID Connect provider](docs/user/security.md#meak-as-an-openid-connect-provider)
- [SSO in distributed MEAK applications](docs/user/security.md#sso-in-distributed-meak-applications)

### Plain HTTP Endpoints For External Clients

- [Plain endpoint annotations](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Controller`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Get`, `@Post`, `@Put`, `@Delete`, `@Head`, `@Options`, `@Trace`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@RequestBody`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@RequestHeader`, `@ResponseHeader`, `@CookieValue`, `@BearerToken`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@UrlParameter` and `@PathVariable`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Produces`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@PublicResources`](docs/user/annotations.md#plain-http-endpoint-annotations)

### Context, Configuration, And Extension Points

- [`@Component`, `@Service`, `@DefaultComponent`](docs/user/annotations.md#class-annotations)
- [`@Bean`](docs/user/annotations.md#method-annotations)
- [`@Inject`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Value`](docs/user/annotations.md#configuration-values)
- [`@Init`](docs/user/annotations.md#method-annotations)
- [`@EventListener`](docs/user/annotations.md#method-annotations)
- [`@Scheduled`](docs/user/scheduled-jobs.md)
- [`@Proxy`](docs/user/advanced/custom-proxies.md)
- [`@UseAdvice`](docs/user/advanced/aspects.md)
- [`@ImportInstances`](docs/user/annotations.md#advanced-and-rarely-needed-annotations)
- [Custom proxies](docs/user/advanced/custom-proxies.md)
- [Aspects and interface advice](docs/user/advanced/aspects.md)
- [Custom JavaScript extension files](docs/user/advanced/custom-javascript.md#register-extension-files)
- [JavaScript extension dependency artifacts, including `meak-javascript-jquery`](docs/user/advanced/custom-javascript.md#add-a-javascript-extension-dependency)
- [Custom EL functions](docs/user/advanced/custom-javascript.md#add-custom-el-functions)
- [Submitting MEAK forms from JavaScript](docs/user/advanced/custom-javascript.md#submit-a-meak-form-from-javascript)

### Testing And Tools

- [Examples and tests](docs/user/examples-and-tests.md)
- [Integration-test browser model](docs/user/advanced/integration-test-browser.md)
- [Drag and drop integration tests](docs/user/drag-and-drop.md#testing)
- [`@MeakTest`](docs/user/examples-and-tests.md)
- [`@Mock`, `@Spy`, and `@Captor`](docs/user/examples-and-tests.md)
- [Gradle plugin and tools](docs/user/gradle-plugin.md)
- [`meakTemplates`](docs/user/gradle-plugin.md#meaktemplates)
- [`meakDomain`](docs/user/gradle-plugin.md#meakdomain)
- [`meakTests`](docs/user/gradle-plugin.md#meaktests)
- [`meakValidate`](docs/user/gradle-plugin.md#meakvalidate)
- [`meakJar`](docs/user/gradle-plugin.md#meakjar)
- [`meakRun`](docs/user/gradle-plugin.md#meakrun)

## Annotation Index

Annotations are grouped by module. For names shared by multiple modules, such as `@PathVariable` and `@Delete`, see the [Java import reference](docs/user/annotations.md#java-import-reference).

### MEAK Controller API

- [`@Action`](docs/user/annotations.md#method-annotations)
- [`@ActionParameter`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Authenticated`](docs/user/annotations.md#class-annotations)
- [`@ClientId`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@ClientState`](docs/user/annotations.md#browser-storage-parameters)
- [`@DefaultHtmlFile`](docs/user/template-location-and-mapping.md#default-templates)
- [`@FormData`](docs/user/forms-and-validation.md#basic-form-binding)
- [`@Frontlet`](docs/user/core-model.md#frontlets)
- [`@FrontletParameter`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@HtmlFile`](docs/user/template-location-and-mapping.md#explicit-template-with-htmlfile)
- [`@ImportInstances`](docs/user/annotations.md#advanced-and-rarely-needed-annotations)
- [`@Include`](docs/user/core-model.md#includes)
- [`@LocalStorage`](docs/user/annotations.md#browser-storage-parameters)
- [`@ModalParameter`](docs/user/modals.md#define-a-modal)
- [`@Modal`](docs/user/modals.md)
- [`@ModelData`](docs/user/core-model.md#model-data)
- [`@NullAllowed`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@OwnedBy`](docs/user/security.md#ownership-checks)
- [`@Page`](docs/user/core-model.md#pages)
- [`@PathVariable`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@QueryParameter`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@RefreshOnUpdateEvents`](docs/user/events.md)
- [`@Roles`](docs/user/security.md#page-and-action-roles)
- [`@Route`](docs/user/routers.md#how-routing-works)
- [`@Router`](docs/user/routers.md)
- [`@ServerOnly`](docs/user/security.md#keep-fields-on-the-server)
- [`@SessionStorage`](docs/user/annotations.md#browser-storage-parameters)
- [`@SharedValue`](docs/user/annotations.md#shared-values)
- [`@Title`](docs/user/annotations.md#method-annotations)
- [`@Upload`](docs/user/forms-and-validation.md#file-uploads)
- [`@UseFormatter`](docs/user/forms-and-validation.md#custom-formatters)
- [`@UserId`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@WelcomePage`](docs/user/core-model.md#pages)

### Local authentication

- [`@Login`](docs/user/annotations.md#recognize-the-built-in-login-marker) marks the built-in login data.

### Validation

- [`@AllElementsMandatory`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@EMail`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@LabelKey`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Mandatory`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@MinLength`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@MaxLength`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@RegExpr`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Validate`](docs/user/annotations.md#parameter-field-and-record-component-annotations)

### Context And Boot

- [`@Bean`](docs/user/annotations.md#method-annotations)
- [`@Component`](docs/user/annotations.md#class-annotations)
- [`@DefaultComponent`](docs/user/annotations.md#class-annotations)
- [`@EventListener`](docs/user/annotations.md#method-annotations)
- [`@Inject`](docs/user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Init`](docs/user/annotations.md#method-annotations)
- [`@Proxy`](docs/user/advanced/custom-proxies.md)
- [`@UseAdvice`](docs/user/advanced/aspects.md)
- [`@Scheduled`](docs/user/scheduled-jobs.md)
- [`@Service`](docs/user/annotations.md#class-annotations)
- [`@Value`](docs/user/annotations.md#configuration-values)
- [`@MeakBootApplication`](docs/user/annotations.md#class-annotations)

### Plain HTTP Controller API For External Clients

- [`@Controller`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Get`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Post`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Put`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@MeakHttpApplication`](docs/user/howtos.md#build-an-http-service)
- [`@Delete`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Head`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Options`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Trace`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@RequestBody`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@RequestHeader`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@ResponseHeader`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@CookieValue`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@BearerToken`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@UrlParameter`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@PathVariable`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@Produces`](docs/user/annotations.md#plain-http-endpoint-annotations)
- [`@PublicResources`](docs/user/annotations.md#plain-http-endpoint-annotations)

### SQL

- [`@Change`](docs/user/sql.md#ddl-builder-and-change-sets)
- [`@ChangeSet`](docs/user/sql.md#ddl-builder-and-change-sets)
- [`@Column`](docs/user/sql.md#entity-mapping)
- [`@Delete`](docs/user/sql.md#delete)
- [`DDL`](docs/user/sql.md#ddl-builder-and-change-sets)
- [`@Entity`](docs/user/sql.md#entity-mapping)
- [`@Function`](docs/user/sql.md#functions-and-stored-procedures)
- [`@Ignore`](docs/user/sql.md#entity-mapping)
- [`@Insert`](docs/user/sql.md#insert-and-update)
- [`@JsonColumn`](docs/user/sql.md#entity-mapping)
- [`@NoColumn`](docs/user/sql.md#entity-mapping)
- [`@OptionalColumn`](docs/user/sql.md#entity-mapping)
- [`@Param`](docs/user/sql.md#select)
- [`@Repository`](docs/user/sql.md#repositories)
- [`@Save`](docs/user/sql.md#save)
- [`@Select`](docs/user/sql.md#select)
- [`@StoredProcedure`](docs/user/sql.md#functions-and-stored-procedures)
- [`@Transactional`](docs/user/sql.md#transactions)
- [`@Update`](docs/user/sql.md#insert-and-update)

### MongoDB

- [`@MongoDocument`](docs/user/mongodb.md#documents)
- [`@MongoField`](docs/user/mongodb.md#documents)
- [`@MongoId`](docs/user/mongodb.md#documents)
- [`@MongoIgnore`](docs/user/mongodb.md#documents)
- [`@MongoQuery`](docs/user/mongodb.md#repositories)
- [`@MongoRepository`](docs/user/mongodb.md#repositories)
- [`@MongoWatch`](docs/user/mongodb.md#change-streams)

### Test Support

- [`@MeakTest`](docs/user/examples-and-tests.md)
- [`@Mock`](docs/user/examples-and-tests.md)
- [`@Spy`](docs/user/examples-and-tests.md)
- [`@Captor`](docs/user/examples-and-tests.md)

## Work On MEAK

Update the user guide and its executable examples when public behavior changes.

### Framework Developer Documentation

- [Architecture](docs/architecture.md)
- [Documentation strategy](docs/framework/documentation-strategy.md)
- [Migration map](docs/framework/migration-map.md)
- [Release security](docs/framework/release-security.md)
- [SQL vendors](docs/framework/sql-vendors.md)

Module README files belong to this layer. They explain internals, design trade-offs and implementation details.

### Agent Documentation

- [Repository instructions](AGENTS.md)
- [Agent documentation rules](docs/agent/documentation-rules.md)
- [Public API orientation](docs/agent/public-api-orientation.md)
- [Security review](docs/agent/security-review.md)

Each module has its own `AGENTS.md` next to its build file.

## Documentation Principle

Documentation examples are part of the public API. A documented example should be copyable into a project and should
become test-covered when the related API stabilizes. When changing public MEAK behavior, update the user documentation
and add or adapt an executable example.

## License

[Apache License 2.0](LICENSE)
