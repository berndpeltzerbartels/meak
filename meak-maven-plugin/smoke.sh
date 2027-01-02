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

expect_rejection() {
    local scenario="$1" expected="$2"
    shift 2
    if run "$@" >rejection.log 2>&1; then
        echo "Maven unexpectedly accepted $scenario" >&2
        return 1
    fi
    if ! grep -Fq "$expected" rejection.log; then
        cat rejection.log >&2
        echo "Missing expected diagnostic: $expected" >&2
        return 1
    fi
    echo "PASS: Maven rejected $scenario as expected."
}

run meak:templates
test -s src/main/java/example/HomePage.html
echo '<html xmlns:m="https://meak.dev/xsd"><body><m:unknown/></body></html>' >src/main/java/example/HomePage.html
expect_rejection 'an unknown MEAK element' 'Unknown MEAK element <m:unknown>' clean test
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

# No clean from here on. Check actual output rather than the development lookup.
template=example/HomePage.html
check_template() {
    run package -DskipTests
    cmp "$1" "target/classes/$2"
    unzip -p target/demo-1.0.jar "$2" | cmp "$1" -
}
mkdir -p src/main/resources/example
echo '<html><body>${greeting} Edited</body></html>' >"src/main/java/$template"
touch -t 200101010101 "src/main/java/$template"
check_template "src/main/java/$template" "$template"
cp "src/main/java/$template" "src/main/resources/$template"
expect_rejection 'a duplicate template' 'Duplicate template example/HomePage.html' package
rm "src/main/java/$template"
echo '<html><body>${greeting} Resources</body></html>' >"src/main/resources/$template"
run meak:templates
test ! -f "src/main/java/$template"
check_template "src/main/resources/$template" "$template"
mkdir -p src/main/resources/shared
mv "src/main/resources/$template" src/main/resources/shared/start.html
awk '/^@Page/ {print "@dev.meak.HtmlFile(\"/shared/start.html\")"} {print}' src/main/java/example/HomePage.java > edited.java
mv edited.java src/main/java/example/HomePage.java
check_template src/main/resources/shared/start.html shared/start.html
test ! -f "target/classes/$template"
if jar tf target/demo-1.0.jar | grep -Fx "$template"; then echo 'Stale template packaged'; exit 1; fi

# Move the annotated template to a fixture JAR. The generator must not shadow it.
jar cf templates.jar -C src/main/resources shared/start.html
rm src/main/resources/shared/start.html
awk '/^  <dependencies>$/ {
    print
    print "    <dependency><groupId>example</groupId><artifactId>templates</artifactId><version>1</version>"
    print "      <scope>system</scope><systemPath>${project.basedir}/templates.jar</systemPath></dependency>"
    next
} {print}' pom.xml > fixture.xml
mv fixture.xml pom.xml
run compile meak:templates test
test ! -e target/classes/shared/start.html
test ! -e src/main/java/shared/start.html
