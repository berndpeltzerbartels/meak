#!/usr/bin/env bash
# Run after publishing the framework into the same local repository Maven uses.
set -euo pipefail
cd "$(dirname "$0")/.."
version=$(sed -n 's/^projectVersion=//p' gradle.properties)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cp meak-maven-plugin/src/test/consumer.xml "$work/pom.xml"
cd "$work"
sed "s/@VERSION@/$version/g" pom.xml > resolved.xml
mv resolved.xml pom.xml
mkdir -p src/main/java/example
mkdir -p src/test/resources
echo "meak.sql.url=jdbc:h2:mem:demo;DB_CLOSE_DELAY=-1" > src/test/resources/application.properties
cat > src/main/java/example/Application.java <<'JAVA'
package example;

import dev.meak.boot.MeakBootApplication;

@MeakBootApplication
public class Application {}
JAVA
cat > src/main/java/example/HomePage.java <<'JAVA'
package example;

import dev.meak.Page;
import dev.meak.ModelData;

@Page("/index.html")
public class HomePage {
    @ModelData("greeting")
    public String greeting() { return "Hello Maven"; }
}
JAVA
run() { mvn -B -ntp "-Dmaven.repo.local=${MEAK_REPOSITORY:-$HOME/.m2/meak-active}" "$@"; }
run meak:templates
test -s src/main/java/example/HomePage.html
echo '<html xmlns:m="https://meak.dev/xsd"><body><m:unknown/></body></html>' >src/main/java/example/HomePage.html
if run clean test >invalid.log 2>&1; then echo 'Invalid template accepted'; exit 1; fi
grep -F "Unknown MEAK element <m:unknown>" invalid.log
echo '<html xmlns:m="https://meak.dev/xsd"><head><title>Home</title></head><body><h1>${greeting}</h1></body></html>' >src/main/java/example/HomePage.html
run meak:validate meak:tests
test -s src/test/java/example/HomePageTest.java
run meak:domain -Dname=Customer -Dpreview=true
test ! -d src/main/java/example/customer
run meak:domain -Dname=Customer
test -s src/main/java/example/customer/CustomerRepository.java
run clean verify
test -s target/classes/example/HomePage.html
test -s target/classes/dev/meak/boot/Runner.class
test -s target/classes/META-INF/meak/framework-components/demo.txt
test -s target/surefire-reports/TEST-example.HomePageTest.xml
