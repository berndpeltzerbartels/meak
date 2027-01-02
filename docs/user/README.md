# User Documentation

[Documentation map](../../README.md)

This branch documents the upcoming 0.8.0 release. For MEAK 0.7.4, use the [published guide](https://meak.dev/docs/guide/) and [build examples](https://meak.dev/docs/gradleplugin.html).

## Fast Path

[Framework capabilities](capabilities.md) · [How-tos by task](howtos.md) · [Glossary](glossary.md)

Start with the [workshop calculator](https://meak.dev/docs/getting-started/quickstart.html) for a minimal application. Follow the [Spring walkthrough](quickstart.md) for forms, SQL and access control. Use the [index in the root README](../../README.md#feature-index) to look up a task, symbol, tag or error message.

For a new build, start with the [Gradle settings](gradle-plugin.md) or the [Maven POM](gradle-plugin.md#maven-plugin) before adding the runtime dependencies.

## Core Documentation

Read these chapters to build normal MEAK applications:

- [Runtime and dependency model](runtime-and-dependencies.md)
- [Dependency matrix](dependency-matrix.md)
- [MEAK Boot Native and cloud-native native-image builds](cloud-native.md)
- [Gradle plugin and tools](gradle-plugin.md)
- [Groovy support](groovy.md)
- [Kotlin support](kotlin.md)
- [Template location and mapping](template-location-and-mapping.md)
- [Core model](core-model.md)
- [Annotation reference](annotations.md)
- [Template syntax](templates.md)
- [Tags and attributes](tags-and-attributes.md)
- [Request lifecycle](request-lifecycle.md)
- [Navigation and responses](navigation.md)
- [Routers](routers.md)
- [Forms and validation](forms-and-validation.md)
- [File uploads](forms-and-validation.md#file-uploads)
- [Modals](modals.md)
- [SQL repositories and DDL change sets](sql.md)
- [MongoDB](mongodb.md)
- [Drag and drop](drag-and-drop.md)
- [Events](events.md)
- [Scheduled jobs, clock times and cron](scheduled-jobs.md)
- [Security](security.md)
- [TOTP two-factor login](security.md#totp-two-factor-login)
- [Troubleshooting](troubleshooting.md)
- [Examples and tests](examples-and-tests.md)

## Advanced Documentation

Optional or specialized capabilities are still important enough to be visible:

- [Microfrontend Architecture and distributed mode](advanced/microfrontend-architecture.md)
- [Reusable web artifacts with replaceable templates](advanced/reusable-web-artifacts.md)
- [Aspects and interface advice](advanced/aspects.md), including the native-image-friendly AOP model
- [Custom proxies](advanced/custom-proxies.md)
- [Explicit SQL transactions](advanced/sql-transactions.md)
- [Custom JavaScript and custom EL functions](advanced/custom-javascript.md)
- [Integration-test browser model](advanced/integration-test-browser.md)
- [MEAK theme](advanced/theme.md)
