# Cloud Native And Native Images

[Documentation map](../../README.md)

MEAK Boot Native is the cloud-native deployment path for standalone MEAK applications. It is meant for applications that
should be compiled to a GraalVM native executable and deployed as a small container or directly as a native process.

The goal is not merely that MEAK does not block native-image builds. MEAK generates the metadata a native image needs:
component catalogs, resource catalogs, reflection configuration, proxy configuration, and a native runner. Application
code should therefore stay close to normal MEAK Boot code.

## Basic Build

Use `meak-boot-native` instead of `meak-boot`:

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.6.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot-native"
}
```

The MEAK Gradle plugin generates the native catalogs and runner when the application depends on `meak-boot-native`.
A native build needs:

- generated component catalogs for framework modules and application classes
- generated resource catalog for HTML, CSS, JavaScript, properties, and other bundled resources
- generated reflection configuration
- generated dynamic proxy configuration
- a generated runner that starts the MEAK Boot Native context
- a local GraalVM installation with `native-image`

The plugin looks for `native-image` in this order: an explicitly configured GraalVM home (`-PgraalVmHome=...` or
`--graal-vm-home=...`), `GRAALVM_HOME`, `JAVA_HOME`, `PATH`, and then common local JDK installation directories. It does
not require a specific GraalVM distribution. If Oracle GraalVM is installed and selected through one of those
mechanisms,
the plugin uses it.

Native Image performance depends noticeably on the GraalVM distribution, version, CPU, and build options. In MEAK'
server-throughput benchmarks, native executables have not consistently beaten the JVM; the strongest reason to choose
native images has been lower memory use, fast startup, and compact deployment. For throughput-sensitive services, test
the exact target environment before assuming a native executable is faster. If Oracle GraalVM performs better for your
workload than another Native Image distribution, point the plugin at that installation explicitly.

### Linux build prerequisites

Build on the target operating system and CPU architecture. On Debian or Ubuntu, install the compiler and zlib development files on the build machine, including in the build stage of a container.

```bash
sudo apt-get install build-essential zlib1g-dev
```

- **`cannot find -lz`** means the linker cannot locate zlib. Check that `zlib1g-dev` is installed in the environment running `native-image`. See the [GraalVM prerequisites](https://www.graalvm.org/jdk21/reference-manual/native-image/) for other platforms.
- **`Java heap space` during native compilation** means the image builder ran out of heap. Check the available RAM and container limit first. If there is enough headroom for Gradle, native tools and the OS, try `./gradlew meakNativeCompile --native-image-args="-J-Xmx5g"`. The example sets a build-time heap limit. The running application has its own memory settings.

### Native tasks

The native plugin tasks are:

```bash
./gradlew meakNativeCompile
./gradlew meakNativeCompileForHost
./gradlew meakNativeRun
./gradlew meakNativeSmokeTest
```

`meakNativeCompile` builds the executable, `meakNativeRun` starts it locally, and `meakNativeSmokeTest` builds the
executable,
starts it on a temporary port, verifies that the HTTP server answers, and stops it again.

To start on a different port, run `./gradlew meakNativeRun --port=9090`. Wait for the startup log, then open the mapped page, for example `http://localhost:9090/index.html`. To start an already compiled Initializr application named `shop` directly on Linux or macOS, run `./build/native/shop 9090` from the project directory. Keep the same working directory when restarting with a file-based database.

`meakNativeCompileForHost` builds a second executable optimized for the current build host and passes `-march=native` to
`native-image`. Use it when the build runs on the same machine, VM, or container type that will later run the binary.
The executable is written next to the portable binary with a `-host` suffix.

MEAK leaves the GraalVM optimization level at the documented native-image default. Additional GraalVM `native-image`
arguments, such as `-O3`, can be passed either as a task option or as a Gradle property:

```bash
./gradlew meakNativeCompile --native-image-args="-O3"
./gradlew meakNativeCompile -PmeakNativeImageArgs="-O3"
./gradlew meakNativeCompileForHost -PmeakNativeImageArgs="-O3"
```

These arguments affect the executable at build time. Runtime arguments for the application still belong to
`meakNativeRun --application-args`. CPU-specific options such as `-march=native` are intentionally isolated in
`meakNativeCompileForHost` because the resulting executable is tied more closely to the build machine.

## Application Entry Point

Application code still starts from a normal MEAK Boot application class:

```java
package example;

import dev.meak.boot.MeakBootApplication;

@MeakBootApplication
class Application {
}
```

For native images, the generated runner uses generated catalogs instead of runtime package scanning.

## Java, Kotlin, And Groovy

MEAK Boot Native supports Java and Kotlin applications. The Gradle plugin generates component catalogs, resource
metadata, reflection/proxy configuration, and the native runner for both source layouts.

Groovy controllers and forms are supported on the JVM path, but not as GraalVM native images. Even with static Groovy
compilation, the Groovy runtime can make dynamic call-site and meta-class infrastructure reachable during native-image
analysis.

If an application must be compiled with `meak-boot-native`, write the native application code in Java or Kotlin.

## Database Modules

Native database support is explicit. Add the normal persistence module plus the native driver module for the DBMS used
by the application.

This is different from a normal JVM build. On the JVM, a JDBC driver can often be added as `runtimeOnly` and discovered
later through `DriverManager` or the Java service loader. A GraalVM native image is closed at build time: the driver
classes, service registrations, resources, reflection needs, and initialization behavior must be known while the
executable is built. If a driver is only treated as an ordinary late runtime dependency, the application may compile and
even work on the JVM but fail during `native-image` or inside the native executable.

The `meak-boot-native-*` database modules make that dependency explicit. They provide tested default driver versions and
put the driver on the native build path in the way MEAK expects. Applications may still override the driver version with
normal Gradle dependency management, but that replacement driver then belongs to the application's native test scope.

The module selects the JDBC driver for the native build. MEAK detects the [DDL dialect](sql.md#choosing-a-driver) from the connection at runtime.

### H2

H2 is useful for local development, tests, small embedded applications, and smoke tests:

```groovy
dependencies {
    implementation "dev.meak:meak-boot-native"
    implementation "dev.meak:meak-sql"
    implementation "dev.meak:meak-boot-native-h2"
}
```

### PostgreSQL

```groovy
dependencies {
    implementation "dev.meak:meak-boot-native"
    implementation "dev.meak:meak-sql"
    implementation "dev.meak:meak-boot-native-postgresql"
}
```

### MariaDB

```groovy
dependencies {
    implementation "dev.meak:meak-boot-native"
    implementation "dev.meak:meak-sql"
    implementation "dev.meak:meak-boot-native-mariadb"
}
```

### MongoDB

```groovy
dependencies {
    implementation "dev.meak:meak-boot-native"
    implementation "dev.meak:meak-boot-native-mongodb"
}
```

## Component Discovery

Normal MEAK Boot can scan the classpath at startup. A native executable cannot rely on the same kind of runtime
discovery.
For native builds, MEAK generates catalogs during the build and starts the context from those catalogs.

This means:

- components, pages, frontlets, modals, includes, repositories, and proxy interfaces must be visible to the build
- artifacts built as MEAK libraries can contribute generated catalogs, so reusable MEAK modules can participate in native
  applications
- source-level Lombok is not a problem for this mechanism because MEAK works with the compiled classes and generated
  catalogs, not with Lombok source transformations at runtime

If you are going to use Lombok as an annotation processor, use a Lombok version that supports the JDK used for the
build. For JDK 21 builds, use Lombok 1.18.34 or newer. Older Lombok versions can fail during compilation before MEAK
native metadata generation starts.

## Reusable Libraries

Reusable MEAK libraries can participate in native applications when they are built with the MEAK Gradle plugin and declare
`meak-boot-native`. Applying `dev.meak.plugin` marks the project as a MEAK artifact; adding `meak-boot-native` opts the
artifact into native metadata generation. The library jar contributes its generated component and native class catalogs,
and the native application consumes those catalogs from its compile and runtime classpath.

A native application does not need source access to every library. It only needs the library artifact on the normal
Gradle classpath, and that artifact must contain the generated MEAK catalog resources.

A library that was not built as a native MEAK artifact does not automatically contribute MEAK components to a native
application. If such a library only provides ordinary helper classes, that is fine. If it contains MEAK components,
pages,
repositories, or other framework-managed classes that should be available in a native executable, build it with the MEAK
plugin and add `meak-boot-native` so the native metadata is part of the jar.

## Bean Methods

`@Bean` methods may return concrete application classes, application interfaces, or application base classes:

```java
import dev.meak.context.Bean;
import dev.meak.context.Component;

@Component
class MailConfiguration {

    @Bean
    MailSender mailSender() {
        return new SmtpMailSender();
    }

    @Bean
    MessageFormatter messageFormatter() {
        return new HtmlMessageFormatter();
    }
}
```

This is important for readable application design. Consumers should depend on the meaningful application type, not on
the concrete implementation class:

```java
import dev.meak.context.Component;

@Component
class CustomerNotifier {

    private final MailSender mailSender;

    CustomerNotifier(MailSender mailSender) {
        this.mailSender = mailSender;
    }
}
```

Avoid strongly generic return types in native applications:

```java
import dev.meak.context.Bean;

@Bean
Object mailSender() {
    return new SmtpMailSender();
}
```

The Java version can work at runtime, but it hides the meaningful type from the generated native metadata. In a native
build, MEAK must know the types that can become beans, dependencies, proxies, and reflection targets. Use a concrete
class, an application interface, or an application base class instead.

## Proxies And AOP

MEAK AOP and SQL repositories are interface-based. MEAK Boot Native deliberately does not use Byte Buddy, CGLIB,
load-time weaving, or runtime bytecode enhancement. This makes native images smaller, easier to reason about, and more
predictable in cloud deployments.

If a component needs advice, use an interface:

```java
interface CustomerService {
    void createCustomer(Customer customer);
}
```

The implementation can carry the annotation, but the component must be injectable through the interface. This also
matches SQL repositories, which are proxy interfaces by design.

## Current Limitations

Native support is young and deliberately explicit. Expect these boundaries:

- the public Gradle plugin workflow for native builds may still change
- driver replacement is allowed, but only the default driver versions from the native DB modules are tested by MEAK
- dynamic runtime classpath scanning is not part of the native startup model
- bytecode-enhanced AOP is intentionally unsupported
- generic `@Bean` return types such as `Object` or broad JDK marker interfaces are not suitable for native metadata

Those restrictions are part of the architecture, not temporary workarounds. They keep the cloud-native path predictable
and close to the normal MEAK programming model.

## Logging

MEAK uses SLF4J. MEAK Boot ships a small default SLF4J provider, so standalone and native applications write framework
logs without requiring every application to add a logging backend first. The default provider is intentionally simple
and writes to the process output, which fits container platforms and local native executables.

Applications that need another logging backend can replace the default through normal Gradle dependency management.

## Bind the server to localhost

For a standalone MEAK Boot or HTTP service **from 0.6.0**, set `meak.server.host=127.0.0.1` in
`application.properties` or set `MEAK_SERVER_HOST=127.0.0.1`. Omit the setting to listen on all interfaces.
A blank or unresolvable value fails startup. For a service on a remote machine, use
`ssh -NT -L 127.0.0.1:8080:127.0.0.1:8080 user@host` and open `http://127.0.0.1:8080/`.

In a bridged Docker container leave the process listening on the container interface and publish
`-p 127.0.0.1:8080:8080` on the host. Binding to loopback inside the container would prevent port forwarding.
In 0.5.1 the standalone server has no bind-host setting. Spring Boot applications use Spring's `server.address`.

## Standalone HTTP services

The [complete HTTP and PostgreSQL project](https://meak.dev/ai/http-service.md) includes the Gradle build, SQL migration, HTTP routes, runtime credentials, native build and container startup. Packaged applications use a generated runner. Put initialization needed outside the IDE in application components.

<!-- since:0.4.0 -->
## Runtime configuration and probes

In standalone applications a JVM system property takes precedence over an environment variable, followed by profile and base properties, then defaults. For `@Value` and `ApplicationProperties.getProperty`, uppercase the name and replace dots and hyphens with underscores. For example `meak.sql.url` maps to `MEAK_SQL_URL`. Supply `MEAK_SQL_USER` and `MEAK_SQL_PASSWORD` through the deployment environment. Set `MEAK_SQL_POOL_ENABLED=true` to use HikariCP when present.

The first argument (`9090` or `--port=9090`) overrides `meak.server.port`. Environment lookup tries `MEAK_SERVER_PORT` then `PORT`. The default is 8080.

Set `MEAK_HEALTH_ENABLED=true` to enable two public GET endpoints. A matching controller route takes precedence. Use `/health/live` for liveness (200 even during database outages) and `/health/ready` for readiness (200 when all checks pass, 503 otherwise). SQL checks a connection, MongoDB uses ping. Register a `dev.meak.context.ReadinessCheck` component for additional dependencies. Configure bounded connection timeouts. Never use database readiness as a restart trigger.
<!-- end-since -->
