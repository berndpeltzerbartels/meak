# MEAK

Build single-page applications in Java, Kotlin or Groovy with server-side controllers and HTML templates. MEAK handles navigation, form submission, validation feedback and partial updates. You can build the application with Gradle or Maven without npm, a separate frontend build or handwritten JavaScript.

## Releases

Read the [release notes](https://meak.dev/docs/releases/) and follow the [migration guide](https://meak.dev/docs/releases/migration.html) for each version you cross. The [changelog](CHANGELOG.md) also lists work in progress.

## Security

The [release dependency report](https://meak.dev/docs/security/dependencies.html) identifies the MEAK version, scan date and exact external runtime libraries checked against OSV. The release build checks transitive dependencies through both Gradle and Maven POM metadata. A matching advisory or incomplete check blocks packaging.

Check your application's resolved dependencies too. Only send fields the signed-in user may see. Enforce permissions on the server for every read and change. See the [security guide](docs/user/security.md).

## Try it

- [Build a workshop price calculator](https://meak.dev/docs/getting-started/quickstart.html) with the language and runtime of your choice. The tutorial includes a Gradle wrapper download and a MEAK integration test.
- [Follow the Spring Boot walkthrough](docs/user/quickstart.md) for forms, SQL and access control.
- [Troubleshoot common errors](docs/user/troubleshooting.md).
- [Read the user guide](docs/user/README.md) or look up a [task, tag or annotation](docs/reference-map.md).

For a standalone Java application, add `build.gradle`. The plugin supplies the test starter and annotation processor.

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.6.0"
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
    <meak.version>0.6.0</meak.version>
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

In a Java application, place these files under a package scanned by your runtime. Assume the root package is `example`. A request supplies the seat count. The controller keeps no shared visitor state.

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

## Choose a runtime

Use [MEAK Boot](docs/user/runtime-and-dependencies.md) for standalone dependency injection and interface-based advice. It supports third-party libraries and factory methods. For [native images](docs/user/cloud-native.md), use Java or Kotlin. Use Spring Boot to keep an existing Spring application context or take advantage of Spring starters.

Larger applications can group controllers, templates, services and repositories by feature. Use [frontlets](docs/user/core-model.md#frontlets) for independent regions, [modals](docs/user/modals.md) for dialogs and [microfrontends](docs/user/advanced/microfrontend-architecture.md) for independently served features.

## Schedule background jobs

In MEAK Boot, add `dev.meak.context.Scheduled` to a parameterless `void` method on a component.
Use `fixedDelay` or `fixedRate` with an explicit `timeUnit` for intervals.

`@Scheduled(at = "*:15")` runs once an hour at 15 minutes past.
`@Scheduled(cron = "0 0 9 * * MON-FRI", zone = "Europe/Berlin")` runs Monday through Friday at 09:00 Berlin time.
Cron requires six fields, starting with seconds. See [scheduled jobs and time zones](docs/user/scheduled-jobs.md).

## Develop with an assistant

Share [llms.txt](https://meak.dev/llms.txt) with your assistant. The [AI guide](https://meak.dev/docs/ai/) covers the project generator, MCP and the optional UI skill.

Use `meak_search` for both examples and [troubleshooting](docs/user/troubleshooting.md). Try `open a dialog` for a worked example or `No modal parameter found for key id` for a specific error. Remove secrets and personal data before sending diagnostics. Use `meak_api` for the exact `@Modal` signature.

## Work on MEAK

See the [architecture](docs/architecture.md), [documentation strategy](docs/framework/documentation-strategy.md), [migration map](docs/framework/migration-map.md) and [repository instructions](AGENTS.md). Update the user guide and its executable examples when public behavior changes.

## License

[Apache License 2.0](LICENSE)
