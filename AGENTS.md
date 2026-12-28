# AGENTS

This file is the repo-wide memory for Codex work on MEAK. Module-level `AGENTS.md` files may add local rules for
specific packages, but the rules here apply to the whole repository.

## Product Direction

MEAK is a Java web framework for building SPA-style applications with plain Java and plain HTML. The public user story
should stay simple: users write Java controllers, pages/frontlets, and templates, and usually do not need a separate
client build or custom JavaScript.

The end-user documentation in `README.md` and `docs/user/` is the primary public knowledge source. Module README files
are mostly for framework development and internal orientation.

Use `frontlet`, not `widget`, in user-facing documentation, public API explanations, and new tests. Remaining `widget`
names should only exist where legacy compatibility or generated output makes that unavoidable.

Distributed application configuration is host-list based. Users provide remote hosts through
`MeakDistributedConfig#getHosts()` or the `meak.distributed.hosts` property. The browser loads `/meak/config` from those
hosts, merges the remote client configs, and derives remote page/frontlet routing from the merged metadata. Do not
reintroduce server-side page/frontlet host maps such as frontlet hosts, frontlet URLs, or page hosts.
For distributed SSO, the browser must send MEAK token cookies to remote MEAK runtimes for both XHR and SSE. The JavaScript
client uses credentialed XHR and opens SSE streams for all configured remote hosts. External OIDC callbacks are normalized
to local MEAK tokens, so distributed MEAK runtimes must share local token verification keys (for example via a shared
`LocalKeyProvider`/keystore setup) if they should accept cookies issued by the shell. The remote runtime's
`ExternalIDPConfig` still matters when that runtime starts or renews an external login flow itself.

External OpenID Connect login is normalized after the callback: MEAK reads the ID token and issues local MEAK application
tokens. Without a `UserAccountService`, the OIDC `sub` claim becomes the MEAK user id; if the provider access token is a
readable JWT with roles in `realm_access.roles` or `resource_access.account.roles`, those roles are copied into the local
MEAK token. Opaque provider tokens, such as common Google access tokens, yield empty local roles unless the application
maps the account through `UserAccountService.saveUserAccount`. When a custom `UserAccountService` exists, MEAK saves or updates
the user account before issuing the local token; this is for profile storage, approval workflows, or role enrichment.
Local username/password login is separate from account mapping: `LocalCredentialService` controls whether MEAK offers the
local form and validates credentials. `meak-local-credentials` provides the Password4j/Argon2id implementation;
`meak-local-credentials-sql` provides the SQL password-hash repository. A single external IDP can redirect directly to the
provider when no local credentials service is present.
For MEAK as an IDP server, user passwords and client secrets are also separate from `IDPService`: use
`IDPCredentialService`. `meak-idp-credentials` provides the Password4j/Argon2id implementation; `meak-idp-credentials-sql`
provides SQL hash storage for IDP user passwords and client secrets.
Use `@Authenticated` for "authenticated user required, no named role required". Empty `@Roles` remains compatible but
should not be shown in new docs or examples. Missing `@Authenticated`/`@Roles` means public access. Authenticated-only
access is the preferred model for community-login applications such as Google sign-in without app-specific roles.
`@Authenticated` may be placed on controllers/frontlets, methods, parameters, or DTO types. If a controller/frontlet is
already annotated, method-level `@Authenticated` on the same controller is redundant and should not be used as a test
proof for method-level behavior. `@Roles` is for named role requirements and should win when combined with
`@Authenticated`.
The EL functions `isUserInRole(role)` and `isUserInRoles(role, ...)` are browser-side visibility helpers only. They may
be used in `m:if`, including with separate role arguments or an array, but examples must still protect the server-side
controller, frontlet, action, parameter, or DTO with `@Authenticated`/`@Roles`.
For custom browser interactions that need to submit an existing MEAK form, use the public JavaScript helper
`MEAK.submitForm(htmlFormId, actionName)`. Do not point users at internal handler APIs such as
`app.tagHandlers.getHandler(...)`.

Simple drag and drop is a public template feature, not a full browser DnD abstraction. Use
`m:drag="from:${field}"` on the source and `m:drop="move(from, target='${targetField}')"` on the target. The drag
side publishes one named value; the drop side calls a normal `@Action`. Prefer named action parameters in examples, for
example `@ActionParameter("from") String from` and `@ActionParameter("target") String target`. Integration tests should
use `dev.meak.test.dom.DragAndDrop`, not hidden `Element` convenience methods.

Modals are public API through `@Modal` and `ModalResponse`. Internally they reuse the frontlet rendering pipeline, but
user-facing docs should present them as modal dialogs, not as a frontlet variant. For dynamic values in HTML, prefer
`m:modal="EditCustomerModal"` plus nested `m:parameter`; modal controllers receive those values with
`@ModalParameter`. E2E coverage should include validation staying inside the modal and `reloadParent()` reloading the
page or exactly the frontlet instance that opened the modal.

For dynamic browser resource attributes, prefer MEAK-prefixed attributes such as
`<img m:src="/img/${file}" alt="">`. MEAK removes `m:src` during initialization and then writes the evaluated value
to the real `src`, avoiding early browser requests for raw template expressions.

## Public Dependencies

Follow docs/user/dependency-matrix.md for combinations. Only mention artifacts that end users should normally declare directly:

- `meak-boot` or `meak-boot-native`
- `meak-http-controller` or `meak-http-controller-native` for HTTP-only apps
- `meak-http-client` for outgoing requests
- `meak-spring`
- `meak-test` only when the application does not use the MEAK Gradle plugin and wants the lower-level integration-test API
- `meak-boot-starter-test` only when the application does not use the MEAK Gradle plugin and wants `@MeakTest` or generated-test style
- `meak-authentication` for login without a local password module
- `meak-totp`
- `meak-local-credentials`
- `meak-local-credentials-sql`
- `meak-idp-server`
- `meak-idp-credentials`
- `meak-idp-credentials-sql`
- `meak-theme`
- `meak-distributed`
- `meak-h2`, `meak-postgresql`, `meak-mysql`, `meak-mariadb`, `meak-oracle`, `meak-sqlserver`
- `meak-sql` with a custom JDBC driver
- `meak-mongodb`

Other modules are internal or transitive unless a specific user-facing reason says otherwise. Do not document internal
SPI modules as user dependencies.
When the MEAK Gradle plugin is used, do not tell users to add `meak-test` or `meak-boot-starter-test`; the plugin configures
the matching test dependency.

The MEAK Gradle plugin should align versionless `dev.meak:*` dependencies to its own version, including Spring apps that
also use Spring dependency management.
For MEAK Boot, `meakJar` relies on the annotation processor-generated `dev.meak.boot.Runner`; user applications need
exactly one `@MeakBootApplication` class so the generated runner can delegate to `MeakBootRunner`.
The Gradle plugin also provides `meakRun` for MEAK Boot projects. It depends on `meakJar` and starts the generated
jar, so changes to the MEAK Boot jar path should keep both tasks aligned.

Unhandled controller exceptions must be logged server-side before they are converted into the `ErrorResponse` that is
sent to the frontend. The frontend error transport is useful for users, but it must not be the only place where a stack
trace is visible during development.

SSE must reconnect on terminal failures and be checked before normal MEAK HTTP requests, but failed SSE reconnects must
not block those requests. If `/meak/events` cannot authenticate renewed tokens, it should return `401` and open no stream;
normal page/action/model requests remain responsible for the visible login/forbidden flow. Do not catch unrelated
runtime failures in the SSE authentication path, because real backend errors must stay visible.
Refresh events must not become a lossy channel during short reconnect gaps. `SseService` keeps recently known clients
for a small TTL and queues targeted, user-targeted, and all-client events until the client reconnects. Permanent
disconnects are naturally forgotten after that reconnect window. Keep this TTL defined through
`ClientConfigService.PENDING_EVENT_TTL_SECONDS` so the server queue window and the browser reconnect configuration stay
aligned.

## Documentation Rules

Documentation must support a user who has no forum, examples repository, or external articles to consult. Prefer
working examples over abstract descriptions.

Do not build a parallel user manual inside agent-only files. `AGENTS.md` files should point agents to the public API,
source code, Javadoc, tests, and `docs/user/`, and record project-specific guardrails. If a user-facing rule belongs in
the manual, update the public documentation instead of hiding it here.

When creating or reviewing example MEAK applications, prefer public annotations and helpers from `meak-controller-api`,
the selected runtime (`meak-boot` or `meak-spring`), and documented feature modules. Do not solve around the framework with
custom JavaScript, raw HTTP endpoints, servlet code, or direct DOM handler calls unless the task is explicitly about
that integration layer.

When a feature supports both MEAK tags and `m:*` attributes, show both forms where the distinction matters. Users should
be able to choose XML-like tags or design-tool-friendly attributes without guessing whether one form is supported.

Keep advanced topics separate when they would distract from building a first useful app. Quickstart material should be
compact, but it must go beyond Hello World.

## Testing Rules

For every bug fix, look for a reasonably small automated regression test. Reproduce the failure before
fixing it whenever feasible. Keep the test with the fix. Prefer a real browser test for failures that
depend on the DOM, cookies, navigation timing, multiple tabs or SSE delivery. Use observable state or
controlled events instead of arbitrary sleeps. If a durable test is disproportionate, record the
reproduction steps and what was checked manually.

When docs contain examples that users are likely to copy, prefer backing them with integration or E2E tests. Avoid
testing every internal detail twice, but cover public behavior and both supported template syntaxes where regressions are
plausible.

Use E2E tests for browser-visible behavior, distributed app behavior, authentication redirects, and cases where the real
client/runtime interaction matters. Use `meak-integration-tests` for fast framework-level behavior and custom JavaScript
runtime coverage. Distributed routing changes should run the distributed E2E suite, because the behavior spans Boot
runtimes, the host-list endpoint, client config merging, CORS, page routing, and frontlet routing.

Before Docker-backed system or platform tests, restart or start Colima and confirm Docker is reachable. The local Docker
context commonly points at Colima, and stale or stopped Colima sockets make Testcontainers fail before the actual MEAK
tests run.

## Security Review Rules

When asked for a security review, check both dependency exposure and MEAK-created attack surfaces. Dependency CVEs matter,
but do not let them crowd out framework-owned issues such as authentication flow, token verification, redirect handling,
cookie flags, authorization annotations, uploads, template/client-side injection, SQL placeholder binding, distributed
CORS/credentials, and logging of sensitive data. Prefer source-backed findings with file paths and tests or concrete
reproduction steps.

## Release Rules

Release ZIP deployment is intentionally kept for now. `createReleaseZip` should publish fresh local artifacts for the
current release coordinates, avoid stale `~/.m2` contents, include Gradle plugin marker artifacts, and regenerate
checksums/signatures.

Do not change the release mechanism just because ZIP upload feels old-fashioned. Replacing it already cost time and is
not currently the goal.

Use `main` as the sole long-lived development branch and the default Buildmatrix reference.
Start each task from an up-to-date `main` on a short-lived topic branch such as `feature/...` or `fix/...`.
Reserve version branches for release preparation and maintenance.

Once the agreed tests pass and the topic branch is clean, merge it into `main`, complete any relevant
changelog entry and push `main`. Verify that the remote contains the work, then delete the topic branch
locally and remotely unless there is an explicit reason to keep it.
At the end of each completed development task, run `./gradlew publishToMavenLocal` so local consumer projects can use
the freshly confirmed snapshot immediately.
If the flow is healthy, there should normally be at most one active topic branch. When more than one exists, inspect and
merge the older or prerequisite branch first instead of stacking unrelated work invisibly.

Do not treat uncommitted work in the active branch as a cautious holding area. It is dangerous because local experiments
then run against a different state than the one that can be pushed, merged, or released. When work is created, stage it
promptly; commits should normally cover the whole repository state instead of hand-picked partial changes. Only make
partial commits when that has been explicitly agreed for the current task. If the tree is puzzling or dirty, clarify the
state before continuing rather than building release assumptions on uncommitted files.

A release candidate always starts from an up-to-date `main`, not from a feature branch. Before creating a release
branch, make sure all intended feature branches have been merged into `main`; any exception must be explicit. Do not
declare a feature branch to be the release candidate by convenience.

The first release-preparation step is always branch cleanup. Before changing versions, creating or updating a release
branch, installing artifacts, or running release tests, fetch/prune all remotes and inspect both local and remote
branches. Any remaining topic or feature branch must be understood carefully: if it contains intended release work, merge
it into `main`, push `main`, and delete the branch locally and remotely. If a branch is deliberately excluded, record
that reason before continuing. The release branch may only be created after this branch inventory is clean.

The release flow is:

1. Fetch/prune all remotes, inspect local and remote branches, merge intended feature branches into `main`, and delete
   merged feature branches locally and remotely. Do not create or update a release branch until this cleanup is complete.
2. Update `main` from `origin/main` and confirm the working tree is clean. Local `main` and `origin/main`
   should not diverge.
3. Create the release branch directly from `main` and push it immediately. Local and remote release branches should
   not diverge.
4. Verify that the intended release version is set everywhere the release uses it, then run `./gradlew clean build
   publishToMavenLocal`.
5. Run the full available test suite without waiting for a special reminder. Phrases such as "full test" mean all
   framework, integration, JavaScript, plugin, and end-to-end tests that are available for the release. This includes
   the external suites in the Spark Buildmatrix. Verify a successful full run for the exact release commit
   and intended suite snapshot. The shared Boot/Spring suite and the current CRM and Chess browser checks
   cover the former standalone CRM and Chess release scenarios. Do not duplicate them with the legacy
   applications. If the matrix is unavailable, run the equivalent current suites separately.
6. Before running `systemTest` or `createReleaseZip`, restart or start Colima and verify `docker info` succeeds.
7. Build the release ZIP from that confirmed release branch. The ZIP task also runs the system tests that verify the
   supported platform variants.
8. If any failure requires a code change, rerun the test that found the failure and every release check that had already
   succeeded before that change. In the end, the ZIP must represent a state that passed the full release check sequence
   without later code changes invalidating earlier results.
9. After the ZIP has been confirmed, write the changelog for the release.
10. After the ZIP has been confirmed, verify and update the release version in the docs. The docs must describe the
    released coordinates, not the previous patch version.
11. Verify that the exact commit used to build the ZIP is on the remote release branch. Record its SHA.
    If the changelog or docs were committed after the build, keep the original build SHA for tagging.
12. Upload the release ZIP. Once publication is confirmed, create and push an annotated tag such as
    `v0.7.1` on the recorded build commit. Never move a published tag.
13. After Maven Central publication, publish the same version to the Gradle Plugin Portal from the recorded
    build commit with `./gradlew :meak-plugin:validatePlugins :meak-plugin:publishPlugins` once authorized.
    Check https://plugins.gradle.org/plugin/dev.meak.plugin and the plugin marker metadata for the new version.
    Verify that a consumer with an empty Gradle user home and default plugin repositories resolves the plugin
    and exposes `meakValidate`. Maven Central resolution alone does not confirm portal activation.
14. Bring release fixes, changelog and docs back to `main` without losing concurrent development.
    After confirmed publication, advance the development version on `main` to the next planned snapshot
    if needed and push `main`. For maintenance releases, preserve any newer development version.

## Open To-dos

- Consider adding navigation and a small frontlet example to the Quickstart if that improves the "read and build along"
  experience without making the guide too long.
- Keep checking that public annotations are documented in `docs/user/` and have useful Javadoc.
