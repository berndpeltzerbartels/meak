# Changelog

## Unreleased

### Added

- Plain MEAK HTTP endpoints accept a `UserContext` parameter and enforce `@Authenticated` and `@Roles`. Review existing controller and method annotations before upgrading. Protected requests return HTTP 401 or 403.
- Submit a form when one of its fields changes with `m:onchange-action="action"` on `<form>` (or `onchange-action` on `<m:form>`), for example to load a record as soon as it is selected. Changes during a refresh or a running change action are submitted once afterwards with the latest values.
- Mark fields and record components with `@ServerOnly` to omit them from MEAK JSON and reject submitted values. Template generation skips these fields and `meakValidate` reports bindings to them.

### Changed

- The Maven consumer smoke test reports expected template rejections as passed checks and prints the Maven log on unexpected failures.
- `meak-theme` adopts the meak.dev palette and header, responsive grids and optional stacked tables. Check custom logos against the dark header. Use `logo="none"` for text-only navigation, `public/theme.css` for overrides or `public/meak-theme-replacement.css` for a standalone stylesheet. Field spans now support all eleven grid columns.
- Form and action binding reuses field and record metadata, including for types without protected fields. Typed HTTP JSON requests reject protected names while reading the body, without building an intermediate JSON tree.

### Fixed

- The GraalJS integration-test client preserves Java backend exceptions when reporting errors. Previously a secondary `WeakSet` error could hide the original cause.
- Gradle Boot builds can reuse the configuration cache for component generation, validation, templates, tests and executable JARs.
- Anonymous requests for pages requiring only authentication now log at DEBUG. Denied role checks still log at WARN.
- Select controls match enum objects by name so editing and saving a form preserves the selected option.
- The integration test browser preserves existing query parameters and encodes additional values passed to `openPage`.
- Single and multiple selections now submit the current options in the test browser. DOM assertions check the requested tag name even when an element has children.
- The JUnit extension reports invalid `@Captor` field types during test setup.

### Migration

- Upgrade all MEAK modules together and restart each instance. Review class-level and method-level access annotations on HTTP controllers. Callers must handle HTTP 401 for a missing login and HTTP 403 for insufficient roles.
- If you customize the theme, check header logos and contrast on small screens. See the [theme guide](docs/user/advanced/theme.md) for overrides and full replacement.

## 0.7.4

### Fixed

- User-targeted refresh events keep reaching open SSE connections after the 60-second reconnect window.
- Login forms explain expired and invalid sign-in requests in the user’s language after the callback redirects back to login.
- Frontlets receive refresh events again when a user returns to a cached page through a link.
- MEAK ignores a mouse click if a refresh changes its action, target container or action parameters between mouse-down and click. This prevents a reordered list from activating the wrong row.
- Frontlet actions retain access to enclosing models. Page actions preserve explicit selections and the latest frontlet values. Nested refreshes use the immediate parent model.
- A parent refresh keeps the current frontlet visible while loading its model, preserving scroll position in lists.
- A parent refresh preserves explicit frontlet navigation and parameters even when the action targets the current default frontlet.

### Migration

No application changes are required when upgrading from 0.7.3. Upgrade all MEAK modules together. Pass stable record IDs to actions in sortable lists so MEAK can detect a change of row under the pointer. Custom login forms can display localized feedback with `<m:global-messages/>`.

## 0.7.3

### Security

- Boot and Spring now isolate the current user across requests on the same thread. A plain MEAK HTTP controller using `UserContext.getInstance()` could previously see a prior request's identity and roles. This also affected the TOTP QR endpoint.

### Migration

Upgrade all MEAK modules together and restart each application instance.

## 0.7.2

### Fixed

- A frontlet refresh triggered by an action now keeps edits made while its model is loading.
- Push updates preserve unsubmitted edits and validation messages while reloading untouched form fields.
- TOTP enrollment only displays the QR code once. Existing secrets cannot be retrieved by submitting the setup form again.
- Frontlet forms now use the frontlet’s declared storage and client state keys when loading and submitting.
- An unchecked checkbox now binds to `false` for a primitive `boolean` record component.
- SQL migrations and generated repository statements now quote names such as `date`, `order` and `group` consistently across supported databases.

### Migration

If your application calls the TOTP provisioning endpoint, scan the QR code from the first successful response. A repeat request for an enrolled account now returns HTTP 409. Use your account recovery process if a user loses access to their authenticator.

## 0.7.1

### Added

- SQL migrations can change column nullability with `alterColumn(...).nullable()` or `.notNull()` before the type, and enforce uniqueness only while a column is null with `addUniqueIndexWhereNull(...)` on all six supported databases.

### Fixed

- Preserve edits made while a form is still loading its data.
- Resolve delegated frontlet actions in the browser across services and avoid loading the same model twice.
- Isolate concurrent H2 transactions and initialize advice instances safely across threads.
- Allow native proxy discovery to continue when optional classes are absent.
- Retry a failed session check once when the event stream reconnects while the check is still pending. This lets the browser return to login if the session expired offline.
- Reload the affected frontlet model when a push refresh overtakes its action response, so a late reply cannot roll back the displayed state.
- Discard late action and validation responses after frontlet navigation or closing a modal. Release the closed dialog's handlers and ignore callbacks from superseded SSE connections.
- The integration-test DOM now detaches replaced content and inserts the children of a document fragment in order. Tests can check node membership with `contains` and `isConnected`.

### Migration

Existing applications need no changes. To use the new DDL methods, upgrade MEAK to 0.7.1 and add a new change to your schema history.

## 0.7.0

### Fixed

- Advice proxies such as `@Transactional` services work in MEAK Boot Native without handwritten `proxy-config.json`. The native-image build registers them from the generated component catalog with the same rules as the runtime.

### Migration

Remove manual advice proxy entries like `[YourService, dev.meak.context.MeakProxy]` after upgrading.

## 0.6.0

### Added

- Bind the standalone server to a specific interface with `meak.server.host` or `MEAK_SERVER_HOST`.

- Schema migrations can depend on several change-set IDs. Use `foreignKey("customers", "id")` to reference a column created in another migration.

- MySQL 8.4 with its own automatically detected DDL dialect, conditional index operations and the `meak-mysql` driver module.
- Oracle Database 23ai and newer and Microsoft SQL Server 2022 support for JDBC repositories and schema changes. MEAK Boot Native adds `meak-oracle` and `meak-sqlserver`.

### Fixed

- Local sessions survive access-cookie expiry while the refresh cookie is valid. Passive model requests and SSE reconnects do not renew the session. Authenticated streams close at their original deadline for a permission check. Older local refresh tokens without a purpose marker require signing in again once the access cookie expires.

- Allow the browser to retry the page check after reconnecting if a previous request failed offline.
- Keep automatically included stylesheets active during SPA navigation.

- Expose persistent token key providers through `meak-authentication` for both Gradle and Maven consumers.
- Honor excluded packages during integration test discovery and serialize access to each simulated browser during background refreshes.

- The Gradle plugin packages native proxy metadata for repository interfaces declared in library modules. Rebuild the library JAR before compiling its consuming native application.

### Migration

- Applications using the built-in local token service need no configuration changes. Custom implementations of `LocalTokenService` must implement `resolveSessionAccount(String renewToken)`. Verify the local refresh token, its purpose and expiry, then resolve the current account without issuing new tokens.

- Replace `meak-boot-http` with `meak-boot`. HTTP controllers include validation. Explicit request validation is still opt-in.
- Replace `meak-boot-native-<database>` with `meak-<database>` on both runtimes. SQL database modules include `meak-sql` and the driver. Keep `meak-sql` with your own driver for custom JVM setups.
- Local password modules and TOTP now include authentication. The SQL IDP credential module includes the IDP server. When using it, supply an `IDPService`. Review custom integrations that used these storage modules in isolation.

- **SQL change sets** replace `previous = BaseSchema.class` with `dependsOn = "base"` when the predecessor declares `@ChangeSet("base")`. Recompile all migration modules. Keep existing set and change IDs to preserve history.

- **Local password login with default keys** requires no OIDC configuration changes.
- **MEAK IDP operators** should upgrade the provider before clients. Older providers may omit the nonce or audience required by the new client.
- **External login** requires an exact issuer match and a single trusted audience. Verify the callback, then test a new login and token renewal.
- **Custom authentication implementations** must update `IDPAuthenticationService.login(IDPServerLogin, String clientId, String nonce)`, implement `ExternalIDPService.getClientId()` and replace `IDPClient.getPublicKeys()` with `getPublicKey(String kid)`.
- **Multiple signing keys** now have a single active signer. Pin its ID and retain older public keys until existing sessions expire. Custom key selectors should override `LocalKeyProvider.signingKeyId()`.

[Upgrade order and key rotation](docs/framework/oidc-upgrade.md)

### Security

- Check the OIDC issuer, client, audience and nonce before account access. Bind MEAK IDP codes to the requesting client and callback.
- Refresh external signing keys on demand and limit error details. Select one active local signing key and retain older public keys for verification.

### Documentation

- Generate a dated dependency report from both release OSV checks and document browser-visible data and signing key changes.
- Show how to link to a record by ID and read the page’s path and query parameters directly in frontlets and modals.

### Tests

- Match the case of the checkbox template on Linux and fix locale-dependent test results. Allow for cold JVM startup on slower build hosts.

- Restore coverage for protected model data, browser storage and page loading. Run JDBC OUT parameter tests on MariaDB and PostgreSQL only.

### Build

- Release packaging now checks each staged Maven publication’s resolved runtime libraries
  against OSV in addition to the Gradle project classpaths. Both checks must pass.

## 0.5.1

### Documentation

- Clarify when to use a separate MEAK OpenID Connect provider and how portal and remote applications share a login.

- Show how to extend generated CRUD with per-user access and approval actions.

- Complete the language reference and add examples for HTTP routes, request validation, SQL mapping, test spies and extension points.

- A tested timesheet shows when to save with a `void` action and when to return an unsaved draft with `@FormData`.

### Migration

- **Applications that pass action parameters** should check their template bindings. Action parameters are input only. Use `@ModelData` to return a value to the template, including values formerly echoed automatically.
- Update the browser runtime and server together. Drag-and-drop sends positional arguments as an ordered list, separate from named parameters. The Java annotation and template syntax stay the same.
- Use only the form name in `m:binding`. Move any query arguments to the submit button or the frontlet opener.

### Fixed

- Report the remote configuration URL and test setup when an in-process test attempts distributed discovery.

- Prevent a replaced default component from being created when its dependencies become available. This also keeps test refresh events on the test publisher.

- Identify the missing form binding and action when a required form is absent from a request.

- Keep local pages and frontlets, including login, when another runtime declares the same ID. Allow the distributed browser client to read the Location response header.

- Report misplaced `<m:global-messages/>` in page validation and identify the required form in the browser error.

- A named action parameter no longer blocks a same-name model refresh. Explicit action results keep priority.
- Application values that share a name with framework context are accessible through `${_meak.model.name}`.
- An omitted optional query parameter stays absent when an action refreshes the page.

## 0.5.0

### Migration

- Standalone MEAK Boot no longer registers a Jackson `ObjectMapper`. Applications that inject it for their own JSON processing must declare `jackson-databind` and provide an `ObjectMapper` bean. Spring Boot applications can continue using Spring's mapper.
- Standalone request handling now uses Gson. Action arguments are still bound after the controller method and parameter annotations are known.

### Added

- Build Java, Kotlin and Groovy projects with the [Maven plugin and BOM](docs/user/gradle-plugin.md#maven-plugin). Both build plugins share generators and native build tooling.
- Schedule MEAK Boot jobs with [clock patterns, six-field cron expressions and time zones](docs/user/scheduled-jobs.md). The first cron field represents seconds.

### Dependencies and release checks

- Remove unused JJWT dependencies and the direct Caffeine dependency from the token module. Keep Mockito in test tooling.
- Verify transitive library dependencies, plugin resolution and a Maven consumer in isolated repositories before packaging.

## 0.4.1

### Security

- Update Netty from 4.2.13.Final to 4.2.22.Final and Jackson from 2.18.8 to 2.18.13 to address published security advisories.
- Align `meak-deserializer` with the framework's Jackson version. Its published dependency previously requested 2.14.1.
- Update Guava to 33.8.0-jre, jsoup to 1.24.1, the PostgreSQL driver to 42.7.15 and the MariaDB driver to 3.5.11.
- Remove unused Nimbus JOSE + JWT, AutoService and Guava dependencies from the IDP client, processor and token modules respectively.
- Check external runtime dependencies of all published modules against OSV before building the release ZIP.

### Migration

- **Applications with dependency overrides**, including Spring Boot dependency management, should check the resolved runtime versions against the security updates in this release. Remove obsolete pins and rerun application tests.

## 0.4.0

### Migration

- Use serialized fields or record components in DTO template expressions. A computed getter alone does not provide a browser value. Run `meakValidate` to check existing templates.
- Use full paths such as `/registration/passwordRepeat` for field errors when several forms participate in an action. Invalid paths now produce a diagnostic.

### Added

- Sign out of the current browser with `m:logout`. This clears local authentication cookies. External identity provider sessions and other devices remain signed in.
- Test several users in one integration context with `createClient(account)`. Use `withLoggedInUser(account)` for authorization checks without writing credentials.
- Configure standalone servers through environment variables, including `PORT` and `MEAK_SERVER_PORT`. Enable optional liveness and readiness endpoints with `MEAK_HEALTH_ENABLED=true`.
- Read generated SQL identities from the record returned by `repository.save(record)`. Mutable entities still receive the generated ID in place.

### Fixed

- Preserve body attributes and calendar dates, keep modal parameters after failed validation and associate short field paths with the submitted form.
- Keep form validation separate from connection errors. Preserve action notifications during background refreshes.
- Serialize SPA navigation and refreshes, skip distributed host discovery in standalone applications and ignore test refresh events before a page opens.
- Recognize Groovy properties in joint compilation and distinguish generated accessors from standalone computed getters.

## 0.3.0

### Migration

- Run `meakValidate` before upgrading templates. Unknown MEAK elements and `m:` attributes now fail validation. Remove redundant `@Frontlet` annotations from `@Modal` classes.

### Added

- Validate the maximum length of strings, collections, maps and arrays with `@MaxLength`.
- Generate a dedicated mapper bean, string length constraints and an editable CRUD workflow test with `meakDomain`.

### Fixed

- Reject whitespace-only strings with `@Mandatory` and preserve whitespace in nonblank input.
- Allow tests to mock `RefreshEventPublisher` without removing the SSE subscription service.
- Keep Lombok on the compiler and annotation processor paths only. Applications no longer inherit a Lombok runtime dependency.
- Support Gradle 9 in project dependency resolution and native builds. Application builds were tested on JDK 17, 21, 25 and 27 with Gradle 9.8.1.
- Resolve MEAK repository factories through the MEAK context in Spring applications so they can use MEAK data sources. Create each proxy once.
- Align the JUnit launcher, Byte Buddy and GraalJS dependencies for tests on recent JDKs.
- Update Mockito to 5.12 so the test starter can mock classes compiled with Java 21.
- Serialize JSON object responses from HTTP controllers and register controllers and Gson in native HTTP services.
- Report validation failures with more context and preserve underlying errors.
- Store, read and query BigInteger and BigDecimal values as BSON Decimal128 without intermediate double conversion.

## 0.2.0

### Breaking changes

- Replace `@MeakBootTest` with `@MeakTest`. Register components explicitly or use `packages` and
  `packageClasses` for scanning. Replace unused `@InTestContext` fields with class registrations.
  Use `@Inject` to access a registered bean. Regenerate generated tests with the matching plugin version.
- `@Mock` and `withMock` supply missing dependencies or replace matching beans in the test context.

### Added

- Generate domain packages, CRUD pages, frontlets and tests with `meakDomain`. Inspect the output with
  `--preview --code` before writing files.
- Map and query MongoDB dates with `LocalDate`, `LocalDateTime` and `Instant` using UTC and millisecond precision.
- Support independent SQL change-set chains in a deterministic order.

### Fixed

- Wait for initial forms and frontlets before exposing controls to clicks or text input.
- Discover pages and change sets registered through component annotations in native applications.
- Exclude class files from native resources even when GraalVM matches paths with a trailing slash.
- Validate Kotlin and Groovy templates and track generated sources in Gradle.
- Keep injected property values out of debug logs.

## 0.1.0 (MEAK)

- Renamed the framework, Gradle tasks, generated types, and runtime identifiers for MEAK.
- Renamed the SQL tables for migration history and stored credentials. Databases created by the predecessor need a schema migration before they can be reused with MEAK.

Earlier entries describe the predecessor releases using current MEAK terminology.

## 0.21.0 - 2026-07-08

### Added

- Extended the `dev.meak.ddl` builder with schema teardown and migration operations, including `dropTable(...)`,
  `alterTable(...)`, table renames, column renames, column type changes, column drops, index drops, and generated
  constraint drops for primary keys, unique constraints, and foreign keys.
- Made DDL index creation explicit: `addIndex(...)`, `addIndexIfNotExists(...)`, `Column.index(...)`, and
  `Column.indexIfNotExists(...)` now require an index name so the same name can be used later with `dropIndex(...)`.

### Removed

- Removed the obsolete duplicate SQL DDL package; the supported public API is `dev.meak.ddl`.

## 0.20.0 - 2026-07-04

### Added

- Added fluent browser-store updates on `PageResponse`, `PageUrlResponse`, and `FrontletResponse` through
  `localStorage(...)`, `sessionStorage(...)`, and `clientState(...)`. Store values are applied before the next page or
  frontlet is rendered, so the target controller can read them in the same navigation flow.
- Added explicit `createTable(...)` and `indexIfNotExists()` variants to the SQL DDL API. Regular `.index()` now renders
  a plain `create index` statement, which avoids unsupported `if not exists` syntax on older MariaDB/MySQL servers.

## 0.18.0 - 2026-06-17

### Added

- Added the `meak-language-metadata` module to publish MEAK template schema metadata separately for IDE and tooling
  integrations.
- Added a portable `meak-sql` DDL builder for H2, MariaDB, and PostgreSQL with `createTableIfNotExists`, primary keys,
  indexes, unique constraints, foreign keys, generated identities, raw SQL execution, and validation for common schema
  mistakes.
- Added fluent `meak-sql` DDL column shortcuts for common field types and single-column primary key, unique, and index
  declarations.
- Added fast-failing `Table.getColumn(String)` and `Column.foreignKey(Column)` shortcuts for single-column SQL DDL
  foreign keys.
- Added dialect-specific quoting for reserved SQL identifiers in the `meak-sql` DDL builder.
- Added `dev.meak.ddl.@ChangeSet` and `dev.meak.ddl.@Change` for automatic linear SQL DDL change-set execution with a
  persistent migration history table. `@ChangeSet` is now also a MEAK/Spring component stereotype.
- Added `@WelcomePage` support for router routes, including method-level `@WelcomePage` on `@Route` methods and
  class-level `@WelcomePage` on routers with exactly one route.
- Clarified router navigation as page navigation and reject frontlet/modal route return types during startup.
- Added the standalone HTTP Controller runtime with `@MeakHttpApplication`, `MeakHttpRunner`, public resource handling, and
  `meak-http-controller-native` for HTTP-controller-only native executables.
- Added a generic SSE endpoint layer shared by Netty/MEAK Boot and Spring, including connection key handling and hub
  tests for multiple browser clients.
- Added local credential modules backed by Password4j, including in-memory abstractions and SQL persistence support.
- Added secure IDP credential storage modules for client and user credentials, including SQL-backed storage.
- Added SQL `DataSourceProvider` support so datasource creation can be supplied consistently in MEAK Boot, Spring, and
  tests.
- Added native build support for HTTP-controller-only applications and host-oriented native compilation options through
  the Gradle plugin.

### Changed

- IDP token generation now applies the configured access, refresh, and ID token validities separately and reports token
  response expiration values as relative durations.
- Moved MEAK template schema resources out of `meak-javascript`, removed the obsolete generated HTML schema, and refreshed
  the MEAK schema metadata for current template elements and attributes.
- Renamed the public user-account abstraction from `UserInfo`/`UserInfoService` to `UserAccount`/`UserAccountService`.
- Kept native runner implementation types out of the user-facing application API; generated code now invokes the native
  runner infrastructure internally.
- Moved the Netty HTTP runtime classes into the HTTP controller module so the HTTP API can run without `meak-boot`.
- Reworked Spring/MEAK HTTP filtering so public resources and MEAK controller handling can coexist more predictably.
- Improved the Gradle plugin's native tasks and generated catalogs, including framework component catalogs and
  configurable native-image arguments.

### Documentation

- Clarified the generated-test documentation example by showing an `@InTestContext` collaborator with its import.
- Documented SQL DDL change sets in the SQL guide, annotation reference, persistence index, and documentation maps.
- Documented the HTTP Controller API as an advanced path, including SSE support and HTTP-controller-only native builds.
- Expanded the cloud-native documentation with generated native runners, native metadata catalogs, nested DTO handling,
  and native database modules.
- Updated security documentation for local credentials, secure IDP credentials, user-account naming, TOTP, and
  distributed SSO behavior.

### Fixed

- Fixed form actions returning `PageUrlResponse` with store data so the browser writes the store values and navigates
  instead of re-rendering the current page.
- Fixed browser parsing of structural MEAK tags inside `<select>` elements by rewriting `meak:foreach` and `meak:if` before
  browser parsing can drop unknown child tags. This covers direct `<select>` usage and select markup inside templates.
- Fixed native component catalog generation so `@Service` classes and generated service components are included.
- Fixed native class catalog generation for nested DTOs, records, validation objects, and inner classes used by
  controller responses and request models.
- Fixed native Netty shutdown handling by avoiding shutdown-class preloading paths that are not available in native
  images.
- Fixed imported-type handling for annotations and model types used by generated metadata.
- Fixed default component replacement behavior and added coverage for explicit default component processors.
- Fixed integration-test DOM behavior for form/select handling and element building.
- Fixed authentication and TOTP tests after the user-account and credential-service changes.

## 0.16.2 - 2026-05-30

### Changed

- Renamed the public MEAK Theme template namespace from `theme:` to `xt:` so themed templates stay compact without using a
  broad or ambiguous prefix.
- Improved themed navigation styling, including clearer nested navigation groups and more stable hover behavior.
- Clarified the release workflow for agent-driven releases, including ZIP verification, changelog updates, documentation
  version checks, and post-release development version bumps.

### Fixed

- Fixed same-page navigation so clicking a link to the current page refreshes page data without replacing the page with
  incomplete markup.
- Fixed frontend error toasts so core server and connection errors use the active theme styling and avoid duplicate
  theme/core handlers.
- Fixed JavaScript error formatting so unhandled XHR-style values are reported with useful status details instead of
  `[object XMLHttpRequest]`.
- Fixed theme namespace validation tests and E2E theme fixtures for the new `xt:` namespace.
- Made the frontlet E2E click counter wait for the asynchronously loaded frontlet model data before parsing the value.

### Documentation

- Documented reusable JavaScript extension artifacts and noted that the same artifact pattern can ship a custom EL
  function library.
- Updated documented Gradle plugin and dependency examples to `0.16.2`.

## 0.16.1 - 2026-05-29

### Changed

- Removed unused public API annotations and hooks that were not fully supported, including `@MainClass`, `@CssFile`,
  `@JavascriptExtension`, and `@LocalDatabase`.
- Removed the unused `FrontletResponse.reloadFrontlet` shortcut to avoid confusion with targeted container/frontlet
  reloads.
- Clarified distributed configuration by documenting the current `hosts` and `origins` setup for MEAK Boot and Spring
  Boot applications.

### Fixed

- Server-side action errors are now surfaced through the built-in toast message UI instead of being left only in the
  rendered page markup.
- `@MeakBootTest` integration contexts now support custom annotations in scanned test applications.
- Template validation now rejects unknown `meak:*` elements instead of silently accepting misspelled framework tags.

### Documentation

- Expanded the annotation, tag, attribute, EL function, include, HTTP controller, and response API documentation.
- Documented generated test setup, Spring bean handling in MEAK tests, and release E2E expectations.
- Updated documented Gradle plugin and dependency examples to `0.16.1`.

## 0.16.0 - 2026-05-27

### Added

- Added method-level `@ClientState`, `@LocalStorage`, and `@SessionStorage` support so simple client-side values can be
  provided and cleared without a dedicated action parameter or form field.
- Added `ToastMessages` as the explicit action response type for toast output.

### Changed

- Removed the experimental `Frontend` response object because mixing frontend state with targeted frontlet responses made
  action refresh behavior ambiguous.
- Split storage-only lifecycle invocation from model/form-data lifecycle invocation so actions no longer trigger redundant
  model reloads when the current frontlet stays in place.

### Fixed

- Fixed shared value refresh after actions by clearing action-phase shared values before follow-up model/form-data
  invocation.
- Fixed frontlet update event refresh handling and remote frontlet response processing.
- Fixed field clearing for client state and browser storage method values when a returned value contains `null` fields.

### Documentation

- Documented the manual release E2E suites and updated the documented MEAK Gradle plugin version to `0.16.0`.

## 0.15.0 - 2026-05-27

### Maintenance

- Documented the release workflow and Git discipline for future agent-driven release work.

## 0.14.0 - 2026-05-27

### Added

- Added explicit parameter scope annotations for controller methods, including `@ActionParameter`, `@FrontletParameter`,
  and `@ModalParameter`, so action, frontlet, and modal values are no longer mixed through one generic parameter channel.
- Added `@ClientState` as the renamed client-side state API, replacing the former client storage naming while keeping the
  request lifecycle explicit.
- Added action-specific business validation through `ValidationFailedException`. Actions can now report global and
  field-bound validation messages without inventing a dedicated validation annotation for one-off business rules.
- Added coverage for repeated anonymous frontlet containers so several instances of the same default frontlet keep their
  own parameters and refresh independently.
- Added an SQL proxy context build regression test for contexts that scan the SQL infrastructure package together with a
  separate application package.

### Fixed

- Fixed frontlet container refresh handling for repeated anonymous containers, especially when update events target all
  instances of one frontlet type.
- Fixed propagation of update event keys when an action response continues into a next controller.
- Improved missing validation message keys by rendering them as `[message.key]` instead of silently returning `null`.
- Tightened template validation around scoped frontend parameters while allowing methods with frontend-provided form data
  and model data to bypass impossible compile-time key checks.

### Documentation

- Documented `ValidationFailedException` as the special-case validation path for action-specific business rules.
- Updated the client state and parameter-scope documentation to match the 0.14.0 API names.

## 0.12.0 - 2026-05-19

### Added

- Added Kotlin support for MEAK Boot applications, including component catalog generation, Kotlin-side template resources,
  form/action handling, and MEAK Boot Native compilation.

## 0.11.2 - 2026-05-19

### Fixed

- Fixed generated MEAK starter tests so they create their integration context in `@BeforeEach` and explicitly register the
  page controller.
- Added plugin functional coverage that generates starter tests in an external Gradle consumer and runs `gradle test` for
  Java and Groovy page setups.
- Fixed SSE reconnect handling after JavaScript encapsulation so actions wait for the restored event stream before
  publishing client events.
- Kept the internal `window.app` object private while exposing small public `window.MEAK` hooks for supported event-stream
  checks.
- Fixed and documented Groovy template handling so HTML files next to Groovy controllers are copied into runtime
  resources.

## 0.11.1 - 2026-05-18

### Fixed

- Published `meak-boot-http` as part of the release so versionless MEAK dependencies managed by the Gradle plugin resolve
  correctly for external consumers.
- Added release artifact validation and an isolated external-consumer smoke test so Maven Central release zips are checked
  without relying on `mavenLocal()`.

## 0.11.0 - 2026-05-18

### Added

- Added MEAK Boot Native support for GraalVM native images, including generated native runners, component catalogs,
  reflection/proxy/resource metadata, and native smoke coverage.
- Added native database support modules for H2, PostgreSQL, MariaDB, and MongoDB.
- Added MEAK Theme DSL support for standard application layouts, forms, navigation, validation-aware generated markup,
  and theme validation integration.
- Added SQL date/time mapping coverage for real PostgreSQL and MariaDB system tests.

### Fixed

- Improved SSE emitter registration so multiple browser windows with the same client id can coexist without reconnect
  storms.
- Improved Safari-compatible local authentication callback handling.

## 0.10.0 - 2026-05-16

### Added

- Added backend router controllers with `@Router` and `@Route` for route-only server-side navigation before a page
  controller is selected.
- Added `meakValidate` as the Gradle task entry point for MEAK validation checks. It validates MEAK template structure,
  required attributes, drag/drop and selection rules, model/form data usage, and supports `--all-errors` to report more
  than the first validation error.
- Expanded `meakTemplates` so generated starter templates include simple output for `@ModelData`, forms for `@FormData`,
  and buttons for standalone `@Action` methods.
- Added Groovy support for the MEAK Gradle plugin: `meakTemplates` and `meakTests` now scan Groovy controllers when the Groovy
  plugin is applied, `meakTests` generates Groovy starter tests for Groovy page controllers, and `meakJar` can package
  applications whose `@MeakBootApplication` class is written in Groovy.
- Added `meak-boot-test-jupiter` and `meak-boot-starter-test`. Generated tests now use `@MeakBootTest`, can receive an
  `IntegrationTestContext` field, and compile in both Java and Groovy variants.
- Renamed the scaffolding Gradle tasks from `templates` and `tests` to `meakTemplates` and `meakTests`.
- Added initial `meak-sql` repository support with `@Repository`, generic `CrudRepository` methods, SQL method
  annotations, entity mapping, and a default MEAK Boot `DataSource`.
- Added optional configuration injection with `@Value(mandatory = false)`.
- Added `@Function` and `@StoredProcedure` for SQL repository methods backed by JDBC callable statements.
- Added `@Transactional` for SQL repository methods. Default repository methods can now group several SQL calls into one
  JDBC transaction with commit on normal return and rollback on exceptions.
- Added request-scoped SQL transaction support through `SqlTransaction`. Connections are opened lazily, shared across SQL
  repository calls in the current request/thread, and closed at request end with automatic commit or rollback.
- Added optional HikariCP connection pooling for the default `meak-sql` `DataSource`.
- Added entity-driven `@Insert`, `@Update`, `@Save`, and `@Delete` handling in `meak-sql`, including composite
  primary-key support for annotated repository methods.
- Added initial `meak-mongodb` support with Mongo document mapping, CRUD repositories, explicit `@MongoQuery` methods, and
  `@MongoWatch` change-stream handlers.

### Fixed

- String-valued `@ModelData` methods are no longer treated as navigation results. String navigation is limited to
  actions and router methods.
- `@HtmlFile("...")` template generation now treats relative paths as relative to the controller package.
- Development resources are resolved from source files again. Templates in `src/main/java` or `src/main/resources` are
  reparsed after timestamp changes, and MEAK Boot public assets such as CSS are read from source files during development.

### Documentation

- Expanded the `meakTemplates` documentation to describe the controller-first workflow and the generated template mapping
  for model data, form data, validation placeholders, and actions.

## 0.9.3 - 2026-05-09

### Fixed

- MEAK Boot now returns framework JSON error responses for unhandled server errors instead of fallback HTML error pages.
  This keeps the browser-side MEAK error handling intact instead of replacing the application view with an HTML error
  document.
- The JavaScript client now handles unexpected non-JSON server error responses more robustly.
- The Gradle plugin's `meakJar` task now fails with a clear message when no `@MeakBootApplication` class generated the
  boot entry point.
- Shared request values no longer leak into normal controller responses unless explicitly returned as model data.
- SSE reconnect handling is more robust before normal MEAK HTTP requests, and short reconnect gaps no longer drop refresh
  events immediately.

### Documentation

- Documented the generated MEAK Boot jar name: `build/libs/<project-name>-<version>.jar`.
- `meakJar` now uses Gradle's normal archive name without adding a `-meak` classifier.
- Documented that `@MeakBootApplication` drives annotation-processor generation of `dev.meak.boot.Runner` for MEAK Boot
  executable jars.
- Documented the supported `@Action` + `@ModelData` combination for action results that should be rendered as model data.
