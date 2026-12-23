# Dependency matrix

[Documentation map](../../README.md)

Choose one runtime, then add the features your application uses. The tables list the direct dependencies for MEAK 0.6.0. All MEAK artifacts use the group `dev.meak`. An API page names the JAR that defines a type. The runtime or feature module often provides that JAR already.

## Choose a runtime

| Application | Declare | Already included |
|---|---|---|
| Standalone SPA | `meak-boot` | Pages, validation, DI, HTTP controllers and the server |
| Spring Boot SPA | `meak-spring` alongside Spring Boot Web | Page, validation and HTTP controller APIs |
| Native SPA | `meak-boot-native` | Boot plus native support |
| HTTP service without pages | `meak-http-controller` or `meak-http-controller-native` | HTTP endpoints, server and request validation |

All SPA runtimes include the account API. Login is optional. All three runtime families include HTTP validation. On an HTTP endpoint use `@RequestBody(validate = true)` to check a DTO before the method runs. An invalid body returns HTTP 400. See [runtime setup](runtime-and-dependencies.md).

## Login and password storage

Choose one login option. The local options include `meak-authentication`. You can supply a [signing key](howtos.md#keep-users-signed-in-across-restarts) or use an external provider with the same login module.

| Requirement | Add to the application runtime |
|---|---|
| External OpenID Connect provider | `meak-authentication` and your provider configuration |
| Your own password verification | `meak-authentication` and an implementation of `LocalCredentialService` |
| MEAK password hashing with your own storage | `meak-local-credentials` and an implementation of `LocalCredentialRepository` |
| MEAK password hashing and SQL storage | `meak-local-credentials-sql` and a database module |
| Second factor for local login | Add `meak-totp` to your chosen password solution, provide a `TOTPStore` and configure its encryption key |
| Separate identity provider with custom credential storage | `meak-idp-server` and an `IDPService` plus your credential implementation |
| Separate identity provider with SQL storage | `meak-idp-credentials-sql`, a database module and an `IDPService` |

The application password module creates the `meak_local_credentials` table for user IDs and password hashes. Your `UserAccountService` supplies accounts and roles. The identity provider has its own credential store. See [security](security.md).

A standalone application with local passwords in H2 needs just these dependencies with the MEAK Gradle plugin.

```groovy
dependencies {
    implementation 'dev.meak:meak-boot'
    implementation 'dev.meak:meak-local-credentials-sql'
    implementation 'dev.meak:meak-h2'
}
```

## Persistence and UI options

Use the same database module on the JVM and in a native image. Each SQL module includes the SQL API and the JDBC driver.

| Database | Declare |
|---|---|
| PostgreSQL | `meak-postgresql` |
| MariaDB | `meak-mariadb` |
| MySQL | `meak-mysql` |
| Oracle | `meak-oracle` |
| Microsoft SQL Server | `meak-sqlserver` |
| H2 | `meak-h2` |
| MongoDB | `meak-mongodb` |
| Your own JDBC driver on the JVM | `meak-sql` and the driver at runtime. Omit `meak-sql` if an SQL credential module already supplies it. |

For a PostgreSQL application using H2 only in tests, add `implementation 'dev.meak:meak-postgresql'` and `testRuntimeOnly 'dev.meak:meak-h2'`. See [SQL configuration](sql.md#choosing-a-driver) and [native builds](cloud-native.md).

| Feature | Declare |
|---|---|
| Remote frontlets | `meak-distributed` in each participating application |
| Optional stylesheets | `meak-theme` |
| jQuery integration | `meak-javascript-jquery` |
| Outgoing calls with the MEAK HTTP client | `meak-http-client` |

## Build and test dependencies

| Build | What to configure |
|---|---|
| Gradle with `dev.meak.plugin` | The plugin aligns versions and supplies `meak-apt` and `meak-boot-starter-test`. For Kotlin configure kapt as shown in the [Kotlin guide](kotlin.md). |
| Maven | Import `meak-bom`, configure `meak-maven-plugin` and `meak-apt`, and declare `meak-boot-starter-test` with test scope. |
| Manually managed tests | Use `meak-test` for the builder API if you supply your own test runner. The starter includes it and the Jupiter integration. |

See the [build examples](gradle-plugin.md). Check the production runtime classpath separately. The test helper brings authentication into tests even when your application has no login dependency.
