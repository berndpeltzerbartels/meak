# MEAK Context

`meak-context` is the lightweight dependency injection and bean container used by MEAK.

It provides the core application context model that is used directly by MEAK modules and indirectly by runtimes such as `meak-boot`.

## Core Concepts

The main annotations and concepts are:

- `@Component`
- `@Inject`
- `@Bean`
- `@Init`
- `@Value`
- `@DefaultComponent`

Together they define how singletons are discovered, created, wired, and optionally replaced.

## `@DefaultComponent`

`@DefaultComponent` marks a component as a fallback implementation.

The rule is:

- if only a `@DefaultComponent` exists for a type, it is used
- if a normal `@Component` exists for the same type, the normal component wins

This replacement behavior applies both to:

- single-value injection
- collection injection

That means a default implementation does not stay in the injected collection once non-default implementations for the same type exist.

`@Bean` methods declared on a replaced default component are also removed together with that component.

This makes `@DefaultComponent` useful for framework modules that want to provide replaceable defaults while allowing applications or higher-level modules to override them cleanly.

## Configuration

`meak-context` supports simple property-based configuration through:

- `application.properties`
- `application-<profile>.properties`

Profiles are activated via:

- system property `meak.profiles`
- environment variable `MEAK_PROFILES`

`@Value` supports both forms:

- `@Value("app.name")`
- `@Value("${app.name}")`

## Typical Use

You usually do not use `meak-context` alone as an application runtime.

Instead:

- `meak-boot` uses it as the standalone runtime container
- other MEAK modules build on it for dependency injection and component replacement

If you want to understand bean wiring, fallback components, or property injection semantics, `meak-context` is the right place to look.

## Java import reference

| Package | Types |
| --- | --- |
| `dev.meak.context` | `Bean`, `Component`, `DefaultComponent`, `Init`, `Inject`, `Value` |
