# Dependency matrix

[Documentation map](../../README.md)

Choose one runtime, then add the features your application uses. The tables list the direct dependencies for MEAK 0.6.0. All MEAK artifacts use the group `dev.meak`. An API page names the JAR that defines a type. The runtime or feature module often provides that JAR already.

## Choose a runtime

| Application | Declare | Already included |
|---|---|---|
| Standalone SPA | `meak-boot` | Pages, forms, validation, DI and the web server |
| Standalone SPA with custom HTTP endpoints | `meak-boot-http` | Boot plus HTTP controller annotations at compile time |
| Spring Boot SPA | `meak-spring` alongside Spring Boot Web | Page, validation and HTTP controller APIs |
| Native SPA | `meak-boot-native` | Boot, HTTP controller API and native support |
| HTTP service without pages | `meak-http-controller` or `meak-http-controller-native` | HTTP endpoints and server |

For an HTTP-only service add `meak-validation` if you validate request bodies. A normal SPA needs no separate HTTP dependency for form actions. See [runtime setup](runtime-and-dependencies.md).

## Login and password storage

Start with `meak-authentication` for application login. It includes `meak-authentication-api`, `meak-idp-client` and `meak-token`. You can configure an external provider or supply a persistent signing key without adding their implementation JARs directly.

| Requirement | Add to the application runtime |
|---|---|
| External OpenID Connect provider | `meak-authentication` and your provider configuration |
| Your own password verification | `meak-authentication` and your implementation of `LocalCredentialService` |
| MEAK password hashing with your own storage | `meak-authentication` and `meak-local-credentials`. Implement `LocalCredentialRepository`. |
| MEAK password hashing and SQL storage | `meak-authentication`, `meak-local-credentials-sql` and a JDBC driver |
| Second factor for local login | Add `meak-totp`, a `TOTPStore` and its encryption key |
| Separate identity provider application | `meak-idp-server`. For built-in hashing choose `meak-idp-credentials` with your own repository or `meak-idp-credentials-sql` with a JDBC driver. |

The SQL password module contributes a schema change for `meak_local_credentials`. It stores user IDs and password hashes. Your `UserAccountService` still supplies accounts and roles. Both SQL credential modules include their corresponding credentials module and `meak-sql`. Neither is needed to consume an external identity provider. See [security](security.md).

For example, a standalone application with local passwords in H2 needs just these dependencies with the MEAK Gradle plugin.

```groovy
dependencies {
    implementation 'dev.meak:meak-boot'
    implementation 'dev.meak:meak-authentication'
    implementation 'dev.meak:meak-local-credentials-sql'
    runtimeOnly 'com.h2database:h2:2.2.224'
}
```

## Persistence and UI options

| Feature | Declare |
|---|---|
| SQL on the JVM | `meak-sql` and your JDBC driver at runtime |
| Native SQL | `meak-sql` plus one driver module from the list below |
| MongoDB | `meak-mongodb` on the JVM or `meak-boot-native-mongodb` for native builds |
| Remote frontlets | `meak-distributed` in each participating application |
| Optional stylesheets | `meak-theme` |
| jQuery integration | `meak-javascript-jquery` |

The [native SQL driver modules](cloud-native.md) are `meak-boot-native-h2`, `meak-boot-native-mariadb`, `meak-boot-native-mysql`, `meak-boot-native-oracle`, `meak-boot-native-postgresql` and `meak-boot-native-sqlserver`. They include the corresponding driver. The native MongoDB module includes `meak-mongodb`.

## Build and test dependencies

| Build | What to configure |
|---|---|
| Gradle with `dev.meak.plugin` | The plugin aligns versions and supplies `meak-apt` and `meak-boot-starter-test`. For Kotlin configure kapt as shown in the [Kotlin guide](kotlin.md). |
| Maven | Import `meak-bom`, configure `meak-maven-plugin` and `meak-apt`, and declare `meak-boot-starter-test` with test scope. |
| Manually managed tests | Use `meak-test` for the builder API if you supply your own test runner. The starter includes it and the Jupiter integration. |

See the [build examples](gradle-plugin.md). Check the production runtime classpath separately. The test helper brings authentication into tests even when your application has no login dependency.
