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
