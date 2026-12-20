# MEAK Boot

`meak-boot` is the lightweight standalone runtime for MEAK applications.

It is meant for applications that want to run MEAK without Spring Boot. The goal is a small runtime model with very little magic:

- package scanning
- dependency injection
- bean factory methods
- property injection with `@Value`
- profile-aware `application.properties`
- embedded Netty-based HTTP runtime

`meak-boot` is intentionally much smaller than Spring Boot. It does not try to provide the same breadth of configuration formats, auto-configuration layers, or infrastructure abstractions.

## Relationship to `meak-context`

`meak-boot` uses `meak-context` as its dependency injection and bean model.

That means concepts such as:

- `@Component`
- `@Bean`
- `@Inject`
- `@Value`
- `@DefaultComponent`

belong conceptually to `meak-context`, even when they are commonly used from a `meak-boot` application.

This README focuses on the standalone runtime behavior of `meak-boot`.
For context and DI rules, see [meak-context/README.md](../meak-context/README.md).

## When to use it

Use `meak-boot` when you want:

- a standalone MEAK application
- a small runtime with predictable behavior
- simple configuration without Spring Boot
- fast startup and low conceptual overhead

If you already use Spring Boot, prefer `meak-spring`.

## Entry Point

Mark your application class with `@MeakBootApplication` and start it through `MeakBootRunner`:

```java
package com.example.demo;

import dev.meak.boot.MeakBootApplication;
import dev.meak.boot.MeakBootRunner;

@MeakBootApplication
public class DemoApplication {

    public static void main(String[] args) {
        MeakBootRunner.run(DemoApplication.class, args);
    }
}
```

The runtime scans the package of the application class and builds a lightweight MEAK `AppContext`.

## Configuration

`meak-boot` supports configuration through Java properties files.

Supported files:

- `application.properties`
- `application-<profile>.properties`

These files are loaded from the classpath.

Later profile-specific files override values from `application.properties`.

### Profiles

Profiles are activated through:

- system property: `meak.profiles`
- environment variable: `MEAK_PROFILES`

Examples:

```bash
java -Dmeak.profiles=dev -jar app.jar
```

```bash
export MEAK_PROFILES=dev,local
```

## `@Value`

Yes, `meak-boot` supports `@Value` through `meak-context`.

Example:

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

Matching `application.properties`:

```properties
app.title=Demo Application
app.port=8080
```

Both forms are supported:

- `@Value("app.title")`
- `@Value("${app.title}")`

If a referenced property is missing, startup fails with a clear error.

## Bean Configuration

Besides component scanning, `meak-boot` also supports bean factory methods via `@Bean`.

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

The exact bean and replacement semantics come from `meak-context`, not from a separate `meak-boot` model.

## Spring Compatibility

`meak-boot` can recognize a small subset of familiar Spring annotations when they are present on the classpath, for example component stereotypes and `@Bean`.

This exists to make migration easier, not to turn `meak-boot` into a Spring clone.

## What `meak-boot` deliberately does not aim to be

`meak-boot` is intentionally conservative.

It does not aim to provide:

- YAML or TOML configuration as a core requirement
- large auto-configuration layers
- many alternative configuration models
- the full Spring ecosystem programming model

That is a design choice, not a missing feature.

The idea is:

- plain Java where possible
- small and explicit infrastructure
- only the minimum configuration mechanism needed by the runtime

## Port Configuration

The HTTP port can be passed as the first application argument:

```bash
java -jar app.jar 9090
```

If no argument is provided, the runtime uses the default server port configured by the Netty server component.

## Summary

`meak-boot` is the standalone, lightweight way to run MEAK.

It gives you:

- standalone runtime
- package scanning
- dependency injection
- `@Bean`
- `@Value`
- `application.properties`
- profile-specific property files

without requiring the larger Spring Boot model.

**Java imports** · `dev.meak.context.DefaultComponent`, `dev.meak.context.Inject`
