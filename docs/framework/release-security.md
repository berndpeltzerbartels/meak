# Release dependency checks

Run `./gradlew checkReleaseDependencies` to check the release before packaging. The
`createReleaseZip` task runs this check on every build. The check requires network access.
It sends the Maven group, artifact name and exact resolved version of each external
runtime dependency to the [OSV batch API](https://google.github.io/osv.dev/post-v1-querybatch/).

The report at `build/reports/security/release-dependencies.txt` lists the versions, the MEAK
modules that use them and links to matching advisories. A match blocks packaging even if
only one published module uses the affected version. Update or remove the dependency and
run the check again. If OSV is unreachable or returns incomplete data, resolve the network
or service issue and rerun the check.

The check covers the Gradle runtime classpaths of projects with Maven publications,
including transitive libraries and published test helpers. An application can resolve
different versions through dependency management. Check the application's own classpath
as well, including dependencies it supplies such as Spring Boot. Build-only dependencies,
test-only classpaths, JavaScript packages and application source code are outside this check.

## Verifying consumer dependencies

Run `./gradlew checkConsumerDependencies` to publish locally and test the staged
artifacts in an isolated Gradle project. The check runs once with Gradle module
metadata and once using Maven POMs. Each classpath starts with a single MEAK dependency.
The examples compile representative page, Boot, HTTP and testing APIs without adding
internal modules. The check does not start applications or run native builds.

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
