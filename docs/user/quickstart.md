# Quickstart

[Documentation map](../../README.md)

This walkthrough creates a small MEAK application with Spring Boot. The standalone MEAK Boot runtime follows the same page,
template, and action model; only the application entry point and dependencies differ.

## Prerequisites

- JDK 17 or 21 for this walkthrough
- Gradle 8.12 or Maven 3.9.9+

For Java 25 or 27, choose the JDK in the [Initializr](https://meak.dev/initializr/) and use the included Gradle 9.8.1 wrapper. Native projects use GraalVM 21.

For an existing Spring Boot web application, keep its entry point, Spring dependency management and package layout. Add the MEAK plugin and `dev.meak:meak-spring` to the application module. Put the page under a package scanned by your existing application. Skip the application class below. Use an unused route if the app already owns the example URL.

Java is the shortest path through this quickstart. MEAK also supports Groovy 4+ and Kotlin controllers and models. See
[Groovy support](groovy.md) and [Kotlin support](kotlin.md) when you want to write the server-side code in another JVM
language.

## Gradle Setup

Gradle finds the MEAK plugin on the Gradle Plugin Portal with the default settings. Keep `io.spring.dependency-management` in this Spring Boot example. It supplies versions for Spring dependencies through the Spring Boot BOM. It does not configure a plugin repository.

Start in an empty directory. Create `settings.gradle` below, run `gradle wrapper --gradle-version 8.12` once, then add `build.gradle`. If your project already includes a wrapper, use it directly. On Windows use `.\gradlew.bat` in PowerShell.

`settings.gradle`

```groovy
rootProject.name = "my-meak-app"
```

`build.gradle`

```groovy
plugins {
    id "java"
    id "org.springframework.boot" version "3.3.0"
    id "io.spring.dependency-management" version "1.1.5"
    id "dev.meak.plugin" version "0.6.0"
}

group = "example"
version = "0.0.1-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation "org.springframework.boot:spring-boot-starter-web"
    implementation "dev.meak:meak-spring"
}

tasks.withType(JavaCompile) {
    options.encoding = "UTF-8"
}

test {
    useJUnitPlatform()
}
```

The `dev.meak.plugin` plugin adds the MEAK annotation processor, copies HTML templates from `src/main/java` into the
runtime resources, configures the MEAK test starter, adds the MEAK scaffolding tasks, aligns MEAK dependency versions to
the plugin version, and adds MEAK Boot run/build tasks when you use `meak-boot`. You do not add `meak-test` or
`meak-boot-starter-test` yourself in this setup; the plugin adds the matching test dependency automatically. See
[Gradle plugin and tools](gradle-plugin.md) for the complete task overview.

## Maven Setup

Use Maven 3.9.9+ with JDK 17 or 21. Create `pom.xml` in the application root. The `<dependencyManagement>` section imports the MEAK BOM to align dependency versions. Maven resolves the MEAK plugin from Maven Central without an extra plugin repository. The plugin checks templates and the annotation processor generates the component registry.

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.2.0</version>
    <relativePath/>
  </parent>
  <groupId>example</groupId>
  <artifactId>demo</artifactId>
  <version>1.0</version>
  <properties>
    <meak.version>0.6.0</meak.version>
    <maven.compiler.release>17</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>dev.meak</groupId><artifactId>meak-bom</artifactId>
        <version>${meak.version}</version><type>pom</type><scope>import</scope>
      </dependency>
    </dependencies>
  </dependencyManagement>
  <dependencies>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
    <dependency><groupId>dev.meak</groupId><artifactId>meak-spring</artifactId></dependency>
    <dependency><groupId>dev.meak</groupId><artifactId>meak-boot-starter-test</artifactId><scope>test</scope></dependency>
  </dependencies>
  <build>
    <plugins>
      <plugin><groupId>org.springframework.boot</groupId><artifactId>spring-boot-maven-plugin</artifactId></plugin>
      <plugin>
        <groupId>dev.meak</groupId><artifactId>meak-maven-plugin</artifactId><version>${meak.version}</version>
        <executions><execution><goals><goal>prepare</goal></goals></execution></executions>
      </plugin>
      <plugin>
        <artifactId>maven-compiler-plugin</artifactId><version>3.14.1</version>
        <configuration>
          <parameters>true</parameters>
          <annotationProcessorPaths>
            <path><groupId>dev.meak</groupId><artifactId>meak-apt</artifactId><version>${meak.version}</version></path>
          </annotationProcessorPaths>
          <compilerArgs><arg>-Ameak.projectDir=${project.basedir}</arg></compilerArgs>
        </configuration>
      </plugin>
      <plugin><artifactId>maven-surefire-plugin</artifactId><version>3.5.4</version></plugin>
    </plugins>
  </build>
</project>
```

## Application Class

`src/main/java/example/Application.java`

```java
package example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

## Where Templates Go

MEAK templates normally live next to the Java controller in the same package. If the controller is:

```text
src/main/java/example/dashboard/DashboardPage.java
```

then the matching template is:

```text
src/main/java/example/dashboard/DashboardPage.html
```

This is intentional. You usually work on the controller and template together, and keeping them side by side makes that
relationship visible in the project tree. The MEAK build plugin copies these HTML files into the application resources
during the build.

The plugin can generate missing templates for page and frontlet controllers:

**Gradle**

```bash
./gradlew meakTemplates
```

**Maven**

```bash
mvn meak:templates
```

Run this after adding a controller when you want MEAK to create the template file in the right package. It is often worth
writing the controller methods first, even if their bodies are still simple. When `meakTemplates` sees `@ModelData`,
`@FormData`, and `@Action` methods, it can generate expressions, repeated blocks, forms, validation message
placeholders,
and action buttons that already match the controller. Generated templates are starting points; edit them like normal
HTML.

The plugin can also generate starter integration tests for page controllers:

**Gradle**

```bash
./gradlew meakTests
```

**Maven**

```bash
mvn meak:tests
```

Generated tests use `@MeakTest`, register the page controller in the MEAK test context, and open the page through its
URL. Gradle adds the test starter automatically. The Maven POM above declares it explicitly. Generated tests compile before the full page
behavior is
implemented, so you can use them for a TDD-style workflow: sketch the page class and its model/form/action methods, run
`./gradlew meakTemplates meakTests` or `mvn meak:templates meak:tests`, edit the generated test until it describes the UI behavior you want, then implement
the services and refine the template until the test passes.

When the first version of a page is ready, run MEAK validation checks manually:

**Gradle**

```bash
./gradlew meakValidate
```

**Maven**

```bash
mvn meak:validate
```

This is also the command you usually want in a CI pipeline. It stops at the first validation problem by default and
points to the affected template file and line.

## First Page

The first page may feel familiar if you remember simpler request-oriented web models: a controller exposes data and a
template renders it. MEAK keeps that simple programming shape, but it is not classic server-side rendering. The browser
runs a SPA-style DOM application; MEAK hides the client-server protocol, DOM replacement, navigation, and refresh logic
under the hood.

`src/main/java/example/dashboard/DashboardPage.java`

```java
package example.dashboard;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.WelcomePage;

@WelcomePage
@Page("/index.html")
class DashboardPage {

    @ModelData
    String title() {
        return "Dashboard";
    }
}
```

Create the template manually or run the template command above and refine the generated content. Because the controller
already has a `title` model method, the generated template contains a `${title}` expression as a useful starting point:

`src/main/java/example/dashboard/DashboardPage.html`

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head>
    <meta charset="UTF-8">
    <title>${title}</title>
</head>
<body>
<h1>${title}</h1>
<p>Your first MEAK page is running.</p>
</body>
</html>
```

Run the app:

**Gradle**

```bash
./gradlew bootRun
```

**Maven**

```bash
mvn spring-boot:run
```

Open:

```text
http://localhost:8080/
```

Expect the heading “Dashboard” and the text “Your first MEAK page is running.” `@WelcomePage` marks the default entry page. The page is also available directly at `/index.html`.

To generate a first test skeleton for the page, run:

**Gradle**

```bash
./gradlew meakTests
```

**Maven**

```bash
mvn meak:tests
```

This creates `src/test/java/example/dashboard/DashboardPageTest.java` if the file does not already exist. The generated
test is intentionally small: it uses `@MeakTest`, registers the page controller in the test context, opens
`/index.html`, and leaves space for assertions against the rendered document.

## Add an Action

The following counter demonstrates a refresh. The page is a singleton. Its mutable field is shared across requests and visitors and increments can race. Keep personal input in a bound form. Persist business state through a service with explicit ownership checks. A field in a singleton service would also be shared.

`src/main/java/example/dashboard/CounterPage.java`

```java
package example.dashboard;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/counter.html")
class CounterPage {

    // Shared demonstration counter. All visitors use the same controller.
    private int count;

    @ModelData
    int count() {
        return count;
    }

    @Action
    void increment() {
        count++;
    }
}
```

`src/main/java/example/dashboard/CounterPage.html`

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head>
    <meta charset="UTF-8">
    <title>Counter</title>
</head>
<body>
<h1>Counter</h1>
<p>Current count: <span id="count">${count}</span></p>
<button id="increment" m:action="increment">Increment</button>
</body>
</html>
```

The action is invoked through MEAK. You do not create a REST endpoint for it.

You can generate the test file with the test generation command above; you do not have to create the boilerplate yourself. The
generated file is intentionally small, so make the behavior explicit by adding the click and assertions:

`src/test/java/example/dashboard/CounterPageTest.java`

```java
package example.dashboard;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@MeakTest(CounterPage.class)
class CounterPageTest {

    @Test
    void incrementUpdatesCounter(IntegrationTestContext context) {
        var client = context.openPage("/counter.html");
        var document = client.getDocument();

        assertEquals("0", document.getElementById("count").getInnerText());

        document.getElementById("increment").click();

        assertEquals("1", document.getElementById("count").getInnerText());
    }
}
```

## Add a Form With Validation

Forms bind HTML controls to a Java object. MEAK deserializes the submitted values, validates annotations, and calls the
action only when validation succeeds. Use the same Customer record for editing and displaying a customer.
The ID is absent for a new customer. When editing, select the row using the authorized route or frontlet
parameter. Never copy a submitted ID into a database row.

`src/main/java/example/customer/Customer.java`

```java
package example.customer;

import dev.meak.validation.EMail;
import dev.meak.validation.LabelKey;
import dev.meak.validation.Mandatory;

record Customer(Long id,
                @Mandatory @LabelKey("customer.name") String name,
                @Mandatory @EMail @LabelKey("customer.email") String email) {
}
```

`src/main/java/example/customer/CustomerNewPage.java`

```java
package example.customer;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.HtmlFile;
import dev.meak.Page;

@Page("/customers/new.html")
@HtmlFile("CustomerFormPage.html")
class CustomerNewPage {

    @FormData("customer")
    Customer customer() {
        return new Customer(null, "", "");
    }

    @Action
    void save(@FormData("customer") Customer customer) {
        // Store the customer in your service or repository.
    }
}
```

`src/main/java/example/customer/CustomerFormPage.html`

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head>
    <meta charset="UTF-8">
    <title>Customer</title>
</head>
<body>
<h1>Customer</h1>

<form m:binding="customer">
    <m:global-messages/>

    <label for="name" m:error-binding="name" m:error-style="color: #b00020">Name</label>
    <input id="name" m:binding="name" m:error-class="error"/>
    <div m:message-for="name"></div>

    <label for="email" m:error-binding="email" m:error-style="color: #b00020">Email</label>
    <input id="email" type="email" m:binding="email" m:error-class="error"/>
    <div m:message-for="email"></div>

    <button type="submit" m:action="save">Save</button>
</form>
</body>
</html>
```

`src/main/resources/messages.properties`

```properties
customer.name=Name
customer.email=Email
validation.mandatory=${label} is required
validation.email=Please enter a valid email address
```

`m:message-for` prints the field message. `<m:global-messages/>` prints form-level validation messages.
`m:error-class`
and `m:error-style` let CSS or inline prototype styling highlight fields and labels while an error exists.

## Add SQL

Add the SQL module and the PostgreSQL driver to your dependencies.

**Gradle**

```groovy
dependencies {
    implementation "dev.meak:meak-spring"
    implementation "dev.meak:meak-sql"
    runtimeOnly "org.postgresql:postgresql:42.7.15"
}
```

**Maven**

```xml
<dependency><groupId>dev.meak</groupId><artifactId>meak-sql</artifactId></dependency>
<dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId><version>42.7.15</version><scope>runtime</scope></dependency>
```

Create a local PostgreSQL database:

```bash
createdb meak_quickstart
```

Point the application at that database:

`src/main/resources/application.properties`

```properties
meak.sql.url=jdbc:postgresql://localhost:5432/meak_quickstart
meak.sql.driver-class-name=org.postgresql.Driver
```

`meak.sql.url` is required when MEAK creates the default SQL `DataSource`. Without it, startup fails before repositories
or DDL change sets can run.

If your local PostgreSQL needs explicit credentials, also add `meak.sql.user` and `meak.sql.password`.

Add a DDL change set for the customer table. MEAK discovers change-set classes at startup, runs missing changes against
the configured `DataSource`, and records them in `__meak_schema_change`, so the table is created without a separate SQL
script:

`src/main/java/example/customer/CustomerSchema.java`

```java
package example.customer;

import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;

@ChangeSet("customer-schema")
class CustomerSchema {

    @Change("001-create-customers")
    void createCustomers(DDL ddl) {
        var customers = ddl.createTable("customers");
        customers.addColumn("id").bigint().generatedIdentity().primaryKey();
        customers.addColumn("name").varchar(200).notNull();
        customers.addColumn("email").varchar(200).notNull();
    }
}
```

Add the SQL entity, repository, mapper and service.

`src/main/java/example/customer/CustomerEntity.java`

```java
package example.customer;

import dev.meak.sql.Entity;

@Entity("customers")
class CustomerEntity {
    Long id;
    String name;
    String email;
}
```

`src/main/java/example/customer/CustomerRepository.java`

```java
package example.customer;

import dev.meak.sql.CrudRepository;
import dev.meak.sql.Repository;

@Repository
interface CustomerRepository extends CrudRepository<CustomerEntity, Long> {
}
```

`src/main/java/example/customer/CustomerService.java`

```java
package example.customer;

import java.util.List;

interface CustomerService {

    List<Customer> findAll();

    Customer newForm();

    Customer editForm(long id);

    void save(Long id, Customer form);
}
```

The mapper handles the editable fields. The service chooses the row to update and keeps control of the ID.

`src/main/java/example/customer/CustomerMapper.java`

```java
package example.customer;

import org.springframework.stereotype.Component;

@Component
class CustomerMapper {

    Customer toModel(CustomerEntity row) {
        return new Customer(row.id, row.name, row.email);
    }

    void update(Customer form, CustomerEntity customer) {
        customer.name = form.name();
        customer.email = form.email();
    }
}
```

`src/main/java/example/customer/CustomerServiceImpl.java`

```java
package example.customer;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customers;
    private final CustomerMapper mapper;

    CustomerServiceImpl(CustomerRepository customers, CustomerMapper mapper) {
        this.customers = customers;
        this.mapper = mapper;
    }

    @Override
    public List<Customer> findAll() {
        return customers.findAll().stream().map(mapper::toModel).toList();
    }

    @Override
    public Customer newForm() {
        return new Customer(null, "", "");
    }

    @Override
    public Customer editForm(long id) {
        return mapper.toModel(customers.findById(id).orElseThrow());
    }

    @Override
    public void save(Long id, Customer form) {
        var customer = id == null ? new CustomerEntity() : customers.findById(id).orElseThrow();
        mapper.update(form, customer);
        customers.save(customer);
    }
}
```

Now let the form page save through the service and navigate back to the customer list:

`src/main/java/example/customer/CustomerNewPage.java`

```java
package example.customer;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.HtmlFile;
import dev.meak.Page;

@Page("/customers/new.html")
@HtmlFile("CustomerFormPage.html")
class CustomerNewPage {

    private final CustomerService customerService;

    CustomerNewPage(CustomerService customerService) {
        this.customerService = customerService;
    }

    @FormData("customer")
    Customer customer() {
        return customerService.newForm();
    }

    @Action
    Class<?> save(@FormData("customer") Customer customer) {
        customerService.save(null, customer);
        return CustomerListPage.class;
    }
}
```

## Add A Customer List

Add a list page and link it to the form page.

`src/main/java/example/customer/CustomerListPage.java`

```java
package example.customer;

import dev.meak.ModelData;
import dev.meak.Page;

import java.util.List;

@Page("/customers.html")
class CustomerListPage {

    private final CustomerService customerService;

    CustomerListPage(CustomerService customerService) {
        this.customerService = customerService;
    }

    @ModelData
    List<Customer> customers() {
        return customerService.findAll();
    }
}
```

`src/main/java/example/customer/CustomerListPage.html`

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head>
    <meta charset="UTF-8">
    <title>Customers</title>
</head>
<body>
<h1>Customers</h1>

<p>
    <a m:page="/customers/new.html">Add customer</a>
</p>

<table>
    <thead>
    <tr>
        <th>Name</th>
        <th>Email</th>
        <th></th>
    </tr>
    </thead>
    <tbody>
    <tr m:repeat="customer:${customers}">
        <td>${customer.name}</td>
        <td>${customer.email}</td>
        <td>
            <a m:page="/customers/${customer.id}/edit.html">Edit</a>
        </td>
    </tr>
    </tbody>
</table>

<p m:if="${empty(customers)}">No customers yet.</p>
</body>
</html>
```

## Add Edit

Use a second page controller for editing, but keep the same `CustomerFormPage.html` template. The page URL carries the
customer id as a path variable.

`src/main/java/example/customer/CustomerEditPage.java`

```java
package example.customer;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.HtmlFile;
import dev.meak.Page;
import dev.meak.PathVariable;

@Page("/customers/{id}/edit.html")
@HtmlFile("CustomerFormPage.html")
class CustomerEditPage {

    private final CustomerService customerService;

    CustomerEditPage(CustomerService customerService) {
        this.customerService = customerService;
    }

    @FormData("customer")
    Customer customer(@PathVariable("id") long id) {
        return customerService.editForm(id);
    }

    @Action
    Class<?> save(@PathVariable("id") long id, @FormData("customer") Customer customer) {
        customerService.save(id, customer);
        return CustomerListPage.class;
    }
}
```

The HTML template does not change. The existing customer id comes from the page URL, not from a hidden form field.

## Move The Customer UI Into Frontlets

The customer pages now work end to end: list, new, edit, validation, and SQL persistence. When a part of the UI should
be modular or replaceable on its own, move it into frontlets. A frontlet has its own controller and template fragment,
and MEAK can reload or replace just that fragment instead of rebuilding the whole page.

`src/main/java/example/customer/CustomerFrontletPage.java`

```java
package example.customer;

import dev.meak.Page;

@Page("/customer-frontlet.html")
class CustomerFrontletPage {
}
```

`src/main/java/example/customer/CustomerFrontletPage.html`

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head>
    <meta charset="UTF-8">
    <title>Customers</title>
</head>
<body>
<h1>Customers</h1>
<main m:frontlet-container="customer-main"
      m:default-frontlet="CustomerListFrontlet"></main>
</body>
</html>
```

`src/main/java/example/customer/CustomerListFrontlet.java`

```java
package example.customer;

import dev.meak.Frontlet;
import dev.meak.ModelData;

import java.util.List;

@Frontlet(containerId = "customer-main")
class CustomerListFrontlet {

    private final CustomerService customerService;

    CustomerListFrontlet(CustomerService customerService) {
        this.customerService = customerService;
    }

    @ModelData
    List<Customer> customers() {
        return customerService.findAll();
    }
}
```

`src/main/java/example/customer/CustomerListFrontlet.html`

```html

<m:template xmlns:m="https://meak.dev/xsd">
    <p>
        <button m:frontlet="CustomerFormFrontlet"
                m:target-container="customer-main">Add customer
        </button>
    </p>

    <table>
        <thead>
        <tr>
            <th>Name</th>
            <th>Email</th>
            <th></th>
        </tr>
        </thead>
        <tbody>
        <tr m:repeat="customer:${customers}">
            <td>${customer.name}</td>
            <td>${customer.email}</td>
            <td>
                <a m:frontlet="CustomerFormFrontlet"
                   m:target-container="customer-main">
                    <m:parameter name="customerId" value="${customer.id}"/>
                    Edit
                </a>
            </td>
        </tr>
        </tbody>
    </table>

    <p m:if="${empty(customers)}">No customers yet.</p>
</m:template>
```

`src/main/java/example/customer/CustomerFormFrontlet.java`

```java
package example.customer;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.NullAllowed;

@Frontlet(containerId = "customer-main")
class CustomerFormFrontlet {

    private final CustomerService customerService;

    CustomerFormFrontlet(CustomerService customerService) {
        this.customerService = customerService;
    }

    @FormData("customer")
    Customer customer(@FrontletParameter("customerId") @NullAllowed Long customerId) {
        return customerId == null ? customerService.newForm() : customerService.editForm(customerId);
    }

    @Action
    Class<?> save(@FrontletParameter("customerId") @NullAllowed Long customerId,
                  @FormData("customer") Customer customer) {
        customerService.save(customerId, customer);
        return CustomerListFrontlet.class;
    }
}
```

`src/main/java/example/customer/CustomerFormFrontlet.html`

```html

<m:template xmlns:m="https://meak.dev/xsd">
    <form m:binding="customer">
        <m:global-messages/>

        <label for="name" m:error-binding="name" m:error-style="color: #b00020">Name</label>
        <input id="name" m:binding="name" m:error-class="error"/>
        <div m:message-for="name"></div>

        <label for="email" m:error-binding="email" m:error-style="color: #b00020">Email</label>
        <input id="email" type="email" m:binding="email" m:error-class="error"/>
        <div m:message-for="email"></div>

        <button type="submit" m:action="save">Save</button>
        <button type="button"
                m:frontlet="CustomerListFrontlet"
                m:target-container="customer-main">Cancel
        </button>
    </form>
</m:template>
```

After a successful save, the action returns `CustomerListFrontlet.class`, so the list replaces the form in the same
container. If validation fails, the action is not called and the form stays visible with validation messages.

Frontlets can read `@PathVariable` values from the current page URL, even when the frontlet itself has no URL. Use
`@FrontletParameter` for values that belong to a specific frontlet instance, such as the `customerId` passed from the
list to the form above. The frontlet action can read the same parameter, so the edit id does not need a hidden form
field.

Frontlets also become useful when an application grows beyond one deployment unit. Pages and frontlets can be served by
different MEAK applications, so teams can split a shell page and selected UI fragments across runtimes. That is an
advanced setup; continue with [Microfrontend Architecture](advanced/microfrontend-architecture.md) when you need it.

## Add Authentication

Add the authentication modules when the customer screen should require a login. Keep the PostgreSQL driver from the SQL step.

**Gradle**

```groovy
dependencies {
    implementation "dev.meak:meak-spring"
    implementation "dev.meak:meak-authentication"
    implementation "dev.meak:meak-local-credentials-sql"
    runtimeOnly "org.postgresql:postgresql:42.7.15"
}
```

**Maven**

```xml
<dependency><groupId>dev.meak</groupId><artifactId>meak-authentication</artifactId></dependency>
<dependency><groupId>dev.meak</groupId><artifactId>meak-local-credentials-sql</artifactId></dependency>
```

Provide a `UserAccountService` for the account and roles. `meak-local-credentials-sql` brings the local credential
service and `meak-sql` transitively, validates the password, and stores the password hash in SQL:

```java
package example.security;

import dev.meak.auth.UserAccount;
import dev.meak.auth.UserAccountImpl;
import dev.meak.auth.UserAccountService;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
class DemoUserAccountService implements UserAccountService<UserAccount> {

    @Override
    public Optional<UserAccount> getUserAccount(String userId) {
        if (!"admin".equals(userId)) {
            return Optional.empty();
        }
        var user = new UserAccountImpl();
        user.setUserId("admin");
        user.setRoles(Set.of("ADMIN"));
        return Optional.of(user);
    }

    @Override
    public void saveUserAccount(UserAccount userAccount) {
        // Store account profile data here if the application needs it.
    }
}
```

Protect the customer page with `@Authenticated` when a login is enough:

```java
package example.customer;

import dev.meak.Page;
import dev.meak.Authenticated;

@Authenticated
@Page("/customer-frontlet.html")
class CustomerFrontletPage {
}
```

Use `@Roles` when named roles are required. For example, keep the list visible to every logged-in user but restrict
saving to admins:

```java
package example.customer;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Frontlet;
import dev.meak.FrontletParameter;
import dev.meak.NullAllowed;
import dev.meak.Roles;

@Frontlet(containerId = "customer-main")
class CustomerFormFrontlet {

    private final CustomerService customerService;

    CustomerFormFrontlet(CustomerService customerService) {
        this.customerService = customerService;
    }

    @FormData("customer")
    Customer customer(@FrontletParameter("customerId") @NullAllowed Long customerId) {
        return customerId == null ? customerService.newForm() : customerService.editForm(customerId);
    }

    @Action
    @Roles("ADMIN")
    Class<?> save(@FrontletParameter("customerId") @NullAllowed Long customerId,
                  @FormData("customer") Customer customer) {
        customerService.save(customerId, customer);
        return CustomerListFrontlet.class;
    }
}
```

The list template can also hide controls that do not match the current user's roles:

```html

<button m:if="isUserInRole('ADMIN')"
        m:frontlet="CustomerFormFrontlet"
        m:target-container="customer-main">Add customer
</button>
```

`isUserInRole(...)` and `isUserInRoles(...)` run in the browser. They are useful for a cleaner UI, but they are not
security. Keep `@Roles` or `@Authenticated` on the Java controller or action that must be protected.
