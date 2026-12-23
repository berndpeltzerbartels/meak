# Release dependency checks

Every `createReleaseZip` runs two independent OSV checks. To run both without creating
a ZIP, use `./gradlew checkReleaseDependencies checkReleasePomDependencies`.

- `checkReleaseDependencies` checks Gradle runtime classpaths of projects with Maven
  publications. Its report is `build/reports/security/release-dependencies.txt`.
- `checkReleasePomDependencies` stages the publications locally and resolves each one
  separately in an isolated Gradle build using only Maven POM metadata. This preserves
  different transitive versions selected for different entry points. Its report is
  `build/reports/security/release-pom-dependencies.txt`.

Both checks require network access. Each sends the Maven group, artifact name and exact
resolved version of each external runtime library to the
[OSV batch API](https://google.github.io/osv.dev/post-v1-querybatch/).
Each report lists the versions, the MEAK publications that use them and links to matching
advisories. A match in either report blocks packaging. Update or remove the dependency and
run the checks again. Failed dependency resolution, unavailable OSV or incomplete results
also block packaging.

Both checks include transitive libraries and published test helpers. An application can resolve
different versions through dependency management. Check the application's own classpath
as well, including dependencies it supplies such as Spring Boot. Build-only dependencies,
test-only classpaths, JavaScript packages and application source code are outside this check.

## Publishing the check result

`createReleaseZip` depends on `releaseSecurityReport`. The latter runs both checks and writes
`docs/framework/security-reports/<version>.json` for a numbered release. Snapshot builds write only to
`build/reports/security/snapshot.json`. Commit the numbered result with the release after the build succeeds.
Use `./gradlew releaseSecurityReport` from the matching release sources to repeat both checks.

The website guide build reads the file matching its version and generates the dependency page, public JSON,
LLM summary and MCP entry. A missing or mismatched report stops the build. Regenerate the guide, search
index and MCP export together. Publish only after verifying the release on Maven Central.

## Verifying consumer dependencies

Run `./gradlew checkConsumerDependencies` to publish locally and test the staged
artifacts in an isolated Gradle project. The check runs once with Gradle module
metadata and once using Maven POMs. Each classpath starts with a single MEAK dependency.
The examples compile representative page, Boot, HTTP and testing APIs without adding
internal modules. The HTTP probe starts with the production runtime classpath and posts invalid and valid
requests. The check also inspects the MySQL and SQL Server JARs for native metadata.
Run the native database suite separately to exercise actual drivers in native images.

[The consumer baseline](../../gradle/consumer/modules.txt) records the current transitive
MEAK modules for each entry point. The middle column is required at compile time and
runtime. The last column is required only at runtime. Both direct and indirect paths
count. Additions are allowed. A lost module or a compilation failure blocks
`createReleaseZip`. Check the impact on existing consumers before accepting a change
to the baseline. Its internal module names are not application setup instructions.

Run `./gradlew :meak-maven-plugin:mavenConsumerSmokeTest` with Maven 3.9.9+ and Bash
on PATH. This mandatory ZIP check starts with a fresh copy of the staged artifacts.
It runs Maven against a sample project, including generation and validation failures.

## Reviewing dependency usage

Run `./gradlew checkDependencyUsage` for a shortlist of external `implementation`
dependencies with a suggested test, compile-only or runtime-only scope. MEAK modules,
public exports and findings based solely on a lack of direct references stay in the
full report. `createReleaseZip` also generates
`build/reports/dependency-analysis/library-review.txt`. Findings do not block
packaging or change declarations. The OSV check remains independent.

Use `./gradlew :meak-test:reason --id org.jsoup:jsoup` to investigate one dependency.
`./gradlew buildHealth` includes the full analysis, including test configurations
and undeclared dependencies.

- Check reflection, service providers and generated code before removing a dependency.
- Use `compileOnly` only if the library can run without the dependency or the host
  supplies it. Test a consumer against the published artifact before narrowing a scope.
- Review public signatures and intentional exports separately. A starter supplies
  dependencies to consumers even when its own classes never reference them.
  The unused-dependency rule explicitly exempts JUnit Jupiter and
  `meak-boot-test-jupiter` in `meak-boot-starter-test`. Both remain in the OSV scan
  through their resolved external runtime dependencies.

## Release notes and migration steps

Move the release entries from Unreleased to a version heading in CHANGELOG.md. Include a Migration section identifying affected users, required actions and rollout order. If no changes are needed, say so. The website generator publishes only versions up to its configured release. Rebuild the website and export the same sections to the Initializr before publishing the site.

For a manual Maven Central upload, use a short plain-text summary in the optional Description field. Replace VERSION with the actual version in both links. Keep the public instructions in the changelog regardless of portal visibility.

    MEAK VERSION
    One sentence about the main changes. Mention required upgrade steps here.
    Release notes https://meak.dev/docs/releases/#vVERSION
    Migration guide https://meak.dev/docs/releases/migration.html#vVERSION
