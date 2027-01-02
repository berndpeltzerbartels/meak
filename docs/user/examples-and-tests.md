# Examples and Tests

[Documentation map](../../README.md)

MEAK documentation examples are part of the public API. A user should be able to copy a documented example into an
application and use it as a starting point.

MEAK also provides fast integration tests. These tests create a lightweight MEAK application context, render pages through
the same controller/template lifecycle as the runtime, and let you inspect and interact with the resulting document.

If your build uses the [MEAK Gradle plugin and tools](gradle-plugin.md), the MEAK test starter and the JUnit 5 test
platform are configured for you. Do not add `meak-test` or `meak-boot-starter-test` yourself in that case; the plugin
keeps
the test dependency on the same version as the plugin.

## Generate Starter Tests

If your build uses the MEAK Gradle plugin, the `meakTests` task can generate missing integration-test skeletons for page
controllers:

```bash
./gradlew meakTests
```

For a page controller such as:

```text
src/main/java/example/dashboard/DashboardPage.java
```

the task creates:

```text
src/test/java/example/dashboard/DashboardPageTest.java
```

The generated test uses `@MeakTest`, registers the page controller in the MEAK test context, opens the page URL from
`@Page`, and starts with a minimal document assertion. It does not overwrite an existing test file:

```java
package example.dashboard;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@MeakTest(DashboardPage.class)
class DashboardPageTest {

    @Test
    void test(IntegrationTestContext context) {
        var client = context.openPage("/dashboard.html");

        assertNotNull(client.getDocument());
    }
}
```

When the MEAK Gradle plugin generated this test, the required `meak-boot-starter-test` dependency has already been added
by
the plugin.

This works well with the template generator:

```bash
./gradlew meakTemplates meakTests
```

A practical TDD workflow is:

1. Create the page class with `@Page`.
2. Sketch the `@ModelData`, `@FormData`, and `@Action` methods that define the page contract.
3. Run `./gradlew meakTemplates meakTests`.
4. Edit the generated test so it describes the UI behavior.
5. Implement the controller, services, and HTML template until the test passes.

Because these tests mostly interact with the rendered UI document, the generated test normally compiles even while the
page still has missing behavior.

## Test A Page

For plugin-based builds, the most compact style is `@MeakTest`. The extension creates the MEAK integration-test
context and supplies it as an `IntegrationTestContext` method parameter or field. This
test style is independent of the application runtime: generated tests use the MEAK test context for MEAK Boot and Spring
Boot applications alike.

```java
package example.products;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@MeakTest({ProductPage.class, ProductService.class})
class ProductPageTest {

    @Test
    void opensProductPage(IntegrationTestContext context) {
        var client = context.openPage("/products/42.html");
        var document = client.getDocument();

        assertNotNull(document);
        assertEquals("Desk", document.getElementByTagName("h1").getInnerText());
    }
}
```

List application classes in `@MeakTest`. Add `packages` or `packageClasses` only when you want a scan.
For example, `@MeakTest(value = ProductPage.class, packages = "example.catalog")` combines both.
Use `@Inject` to access a registered bean. A single field needs exactly one matching instance.
A collection receives all matching instances.

`@Mock` and `IntegrationTestContext.builder().withMock(mock)` supply a missing dependency or replace one matching bean.
See [Mock a service with Mockito](#mock-a-service-with-mockito) for the Gradle dependency and a complete test.
Multiple matching beans are ambiguous. Mock a specific implementation to keep other collection members.
When a factory declares the mocked interface, MEAK skips the factory method. When it declares a broader type,
MEAK may need to call the factory to identify the actual implementation. Mock the declared type to avoid factory side effects.

```java
import dev.meak.boot.test.MeakTest;
import dev.meak.context.Inject;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@MeakTest({ProductPage.class, ProductService.class})
class ProductPageTest {

    private IntegrationTestContext context;

    @Inject
    private ProductService productService;

    @Test
    void savesProduct() {
        var client = context.openPage("/products.html");

        client.getDocument().getInputElementById("name").setValue("Desk");
        client.getDocument().getElementById("save").click();

        assertEquals("Desk", productService.savedName());
    }
}
```

If the test needs an object produced by a factory method, include the configuration class in the test annotation and
use MEAK `dev.meak.context.Bean` methods. The generated test runs against the MEAK integration-test context, not a Spring
`ApplicationContext`, so Spring `org.springframework.context.annotation.Bean` methods are not picked up here unless you
configure that annotation explicitly on a manually built context. The test class itself is part of the MEAK context, and
scanned test components participate in normal constructor injection and bean creation.

```java
package example.products;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.Bean;
import dev.meak.context.Component;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@MeakTest({ProductPage.class, ProductPageTest.ProductTestConfig.class})
class ProductPageTest {

    private IntegrationTestContext context;

    @Test
    void opensProductPage() {
        var client = context.openPage("/products.html");
        assertEquals("Desk", client.getDocument().getElementById("name").getInnerText());
    }

    @Component
    static class ProductTestConfig {

        @Bean
        ProductCatalog productCatalog() {
            return ProductCatalog.inMemory();
        }
    }
}
```

If the application already has a small Spring-style test configuration that you want to reuse, build the test context
explicitly and tell MEAK which annotations should mark configuration classes and factory methods:

```java
package example.products;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductPageTest {

    private IntegrationTestContext context;

    @BeforeEach
    void setUp() {
        context = IntegrationTestContext.builder()
                .withBasePackageClass(ProductPageTest.class)
                .withComponentAnnotation(Configuration.class)
                .withBeanMethodAnnotation(Bean.class)
                .build();
    }

    @Test
    void opensProductPage() {
        var client = context.openPage("/products.html");

        assertEquals("Desk", client.getDocument().getElementById("name").getInnerText());
    }

    @Configuration
    static class ProductTestConfig {

        @Bean
        ProductCatalog productCatalog() {
            return ProductCatalog.inMemory();
        }
    }
}
```

For small explicit tests, or for builds that do not use the plugin test starter, create an `IntegrationTestContext`
yourself with the page controller and the services it needs. You can pass classes, which MEAK will instantiate, or
ready-made instances such as mocks, test containers, or objects that cannot be created by a no-argument constructor or
an ordinary MEAK `@Bean` method.

```java
package example.products;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductPageTest {

    private IntegrationTestContext context;
    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService() {
            @Override
            public Product findById(long id) {
                return new Product(id, "Desk", "129.00");
            }
        };
        context = IntegrationTestContext.builder()
                .withSingleton(ProductPage.class)
                .withSingleton(productService)
                .build();
    }

    @Test
    void rendersProductFromUrl() {
        var result = context.openPage("/products/42.html");
        var document = result.getDocument();

        assertEquals("Desk", document.getElementByTagName("h1").getInnerText());
        assertEquals("129.00", document.getElementById("price").getInnerText());
    }
}
```

The matching controller can be ordinary application code:

```java
package example.products;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;

@Page("/products/{id}.html")
class ProductPage {

    private final ProductService productService;

    ProductPage(ProductService productService) {
        this.productService = productService;
    }

    @ModelData("product")
    Product product(@PathVariable("id") long id) {
        return productService.findById(id);
    }
}
```

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head><title>${product.name}</title></head>
<body>
    <h1>${product.name}</h1>
    <p id="price">${product.price}</p>
</body>
</html>
```

Prefer opening pages by URL when the URL matters. It tests the `@Page` mapping, path variables, and query parameters.
Opening by class is useful for very small tests where the URL is not part of the behavior.

## Interact With The Document

After a rejected Save, assert the visible field message and verify that nothing was saved. Correct the
input in the open form and save again. A visible Save button alone cannot distinguish validation from
a failed request. If an element is unexpectedly missing after a click, check the test report for
`Unhandled controller exception` and the underlying `Caused by` before changing the selector.

<!-- since:0.3.0 -->
An unhandled controller failure during a page load or interaction fails that test call with the original
exception attached. A validation rejection or a handled exception still follows the normal UI flow.
Direct `context.invokeBackend(...)` calls still return the HTTP response for status and body assertions.
<!-- end-since -->

The rendered document supports DOM-style lookup and interaction. After opening a page, navigate by clicking links or
buttons instead of calling `openPage` again in the same flow.

To check that a dialog was removed, keep its element before closing it and assert that
`dialog.isConnected()` returns false afterwards. Use `dialog.contains(child)` to check membership in
the subtree, even when detached. In JavaScript tests, read `dialog.isConnected` as a boolean property.
The test DOM uses GraalJS proxies. Use a real browser to measure garbage collection or retained listeners.

```java
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Test
void actionUpdatesThePage() {
    var result = context.openPage("/counter.html");
    var document = result.getDocument();

    assertEquals("0", document.getElementById("count").getInnerText());

    document.getElementById("increment").click();

    assertEquals("1", document.getElementById("count").getInnerText());
}
```

Forms can be tested the same way: set form control values, click the submit button, and assert the rendered validation
or navigation result.

## Test Drag And Drop

Use `DragAndDrop` from `meak-test` for MEAK drag and drop actions. The helper sends `dragstart`, `dragover`, and `drop`
with one shared `DataTransfer` object, so the test follows the same public interaction model as the browser feature.

```java
import dev.meak.test.dom.DragAndDrop;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Test
void dropCallsTheAction() {
    var result = context.openPage("/drag-drop.html");
    var document = result.getDocument();

    new DragAndDrop(
            document.getElementById("source"),
            document.getElementById("target")
    ).doDragAndDrop();

    assertEquals("a2", boardService.lastFrom());
    assertEquals("a4", boardService.lastTo());
}
```

The matching template can use normal `m:drag` and `m:drop` attributes:

```html

<div id="source" m:drag="from:${source}">Source</div>
<div id="target" m:drop="move(from, to='${target}')">Target</div>
```

See [Drag and drop](drag-and-drop.md) for the template syntax.

## Mock a service with Mockito

Use a mock for a UI test that needs predictable service results without starting a database.
In the [Customer example](https://meak.dev/ai/examples/customer.md), the list frontlet calls `CustomerService.all()`.
Include the page and its frontlets in `@MeakTest`. The `@Mock` field supplies the service to their constructors.

The MEAK Boot test starter includes Mockito at runtime. To import `when` and `verify` in Java, add this line
inside the existing Gradle `dependencies` block if Mockito is missing from the test compile classpath.

```groovy
testImplementation "org.mockito:mockito-core:5.2.0"
```

Save this file as `src/test/java/example/customer/CustomerListTest.java`. Set up the return value before
opening the page because MEAK loads the list during rendering.

```java
package example.customer;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.IntegrationTestContext;
import dev.meak.test.Mock;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@MeakTest({CustomersPage.class, CustomerListFrontlet.class, CustomerFormFrontlet.class})
class CustomerListTest {
    @Mock CustomerService service;

    @Test
    void displaysCustomerFromService(IntegrationTestContext context) {
        when(service.all()).thenReturn(List.of(new Customer(7L, "Ada", "ada@example.org")));

        var page = context.openPage("/customers.html");
        assertEquals("Ada", page.getDocument().getElementById("name-7").getInnerText());
        verify(service).all();
    }
}
```

Run `./gradlew test --tests example.customer.CustomerListTest`. Use the static Mockito method
`when(service.all()).thenReturn(...)`. The service interface has no `when` method.
If several actions need to share state, pass a small in-memory implementation to `withSingleton` instead.

## Verify a refresh event

To check the decision to publish, add `@Mock RefreshEventPublisher events;` to the test using `dev.meak.test.Mock` and `dev.meak.RefreshEventPublisher`. After a rejected submit, call `Mockito.verify(events, Mockito.never()).publishToAll("orders-changed")`. Correct the form, save and call `Mockito.verify(events).publishToAll("orders-changed")` to check exactly one call.

A mock records calls without delivering them. For [delivery to another browser](events.md#test-a-shared-list-with-two-editors), use two sessions with the real publisher.

## Test API at a glance

Choose one context setup per test. Both examples open the customer list from the Java customer project.

**JUnit Jupiter with annotations.** Use this for generated tests and when the same setup works for the whole class.
The extension supplies the context as a test method parameter. Alternatively declare an unannotated field
`private IntegrationTestContext context;` in the test class. Never add `@Inject` to that field. Use `@Inject`
for application beans, such as a service registered in the test context.

```java
package example.customer;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@MeakTest(packageClasses = CustomersPage.class)
class AnnotatedListTest {
    @Test
    void opensList(IntegrationTestContext context) {
        var doc = context.openPage("/customers.html").getDocument();
        assertNotNull(doc.getElementById("add"));
    }
}
```

**Explicit builder.** Use this for handwritten tests with different dependencies, login identities or data setup per test.
Call `build()` inside the test without `@MeakTest`. This example scans the same package. To skip scanning,
register just the required classes and instances with `withSingleton` as shown below.

```java
package example.customer;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BuilderListTest {
    @Test
    void opensList() {
        var context = IntegrationTestContext.builder()
                .withBasePackageClass(CustomersPage.class)
                .build();
        var doc = context.openPage("/customers.html").getDocument();
        assertNotNull(doc.getElementById("add"));
    }
}
```

For role checks use `withLoggedInUser(user)`. A password also seeds the account and credentials.
The browser connection itself requires a browser test.

| Type | Calls for a typical UI test |
| --- | --- |
| `dev.meak.context.IntegrationTestContext` | `builder()`, `context.getSingleton(OrderService.class)`, `getOptionalSingleton(type)`, `openPage("/orders.html")`, `createClient(account)`, `simulatePushEvent(key)` |
| `IntegrationTestContext.Builder` | `withSingleton(type)` or `withSingleton(instance)`, `withMock(type, mock)`, `withBasePackageClass(type)`, `withPackage(name)`, `withLoggedInUser(account, password)`, `build()` |
| `dev.meak.context.TestClient` | `getDocument()`, `getWindow().location.href`, `openPage(uri)` |
| `dev.meak.test.dom.Document` | `getElementById(id)`, `getInputElementById(id)`, `querySelector(selector)`, `querySelectorAll(selector)` |
| `dev.meak.test.dom.Element` | `click()`, `getInnerText()`, `getAttribute(name)`. Use `getValue()` and `setValue(text)` on `dev.meak.test.dom.InputElement`. |

Use `getSingleton`, not Spring's `getBean`. Each `context.openPage(uri)` returns a client. Use `client.openPage(uri)` to navigate the same client. Look up elements again after an action replaces their container.

The test publisher ignores events before the first page opens. To test refresh delivery, always open the observing page before the change.

For other signatures use `meak_api` or `POST /api` with `{"symbol":"IntegrationTestContext"}`.
Maven Central provides source and Javadoc JARs for `dev.meak:meak-test:0.7.4`.

## Build The Test Context

Register individual classes or instances when you want a small, explicit test. Here `productService` is an
instance of the service required by the page.

```java
import dev.meak.context.IntegrationTestContext;

var context = IntegrationTestContext.builder()
        .withSingleton(ProductPage.class)
        .withSingleton(productService)
        .build();
```

Use package scanning when the test should load a larger slice.

```java
import dev.meak.context.IntegrationTestContext;

var context = IntegrationTestContext.builder()
        .withBasePackageClass(Application.class)
        .build();
```

You can also include and exclude packages explicitly.

```java
import dev.meak.context.IntegrationTestContext;

var context = IntegrationTestContext.builder()
        .withPackage("example.products")
        .withoutPackage("example.products.external")
        .build();
```

From 0.6.0, `withoutPackage` and `withoutBasePackageClass` exclude that package and its subpackages from
discovery, including components with startup listeners. Explicit singletons are still included.
In earlier versions these exclusions have no effect. To isolate a test on those versions, register only
the required application classes and fixtures with `withSingleton` instead of scanning the application package.
An instance passed to `withMock(Service.class, replacement)` overrides a dependency. It does not exclude an entire package.

The MEAK test context recognizes MEAK context annotations and common Spring stereotypes for component discovery, but it is
not a real Spring application context. It is deliberately smaller and faster.

## Authentication In Tests

For protected pages, provide a logged-in user in the test context:

```java
import dev.meak.auth.UserAccountImpl;
import dev.meak.context.IntegrationTestContext;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;

@BeforeEach
void setUp() {
    var user = new UserAccountImpl();
    user.setUserId("u-1");
    user.setName("Ada");
    user.setRoles(Set.of("USER", "ADMIN"));

    context = IntegrationTestContext.builder()
            .withSingleton(AccountPage.class)
            .withLoggedInUser(user)
            .build();
}
```

Use this for pages that inject `@UserId` or require `@Roles`. Without a password MEAK supplies the identity
without writing to the account service. With a non-null password the builder also calls
`UserAccountService.saveUserAccount` and `LocalCredentialService.setPassword` when building the context.
Read-only local account services can reject that write. The default `TestLocalCredentialService` keeps passwords
in memory. A SQL credential repository cannot see those test entries. Verify real credential storage separately.
Avoid adding production caches to make a simulated login visible in SQL.

<!-- since:0.4.0 -->
For identity-only tests use `withLoggedInUser(user)`. It has the same behavior as passing a null password.
<!-- end-since -->

<!-- since:0.4.0 -->
## Test several players

Use one context for shared repositories and services. Each client owns a separate document, browser storage
and identity. Passing an account simulates authorization without creating a password. Pass `null` for a guest.
In a test with two existing `UserAccount` instances and a context that includes the game controllers:

```java
import dev.meak.RefreshEventPublisher;
import dev.meak.context.TestClient;

TestClient white = context.createClient(alice);
TestClient black = context.createClient(bob);
white.openPage("/games.html");
black.openPage("/games.html");
white.getDocument().getElementById("move").click();
context.getSingleton(RefreshEventPublisher.class).publishToUser("turn", bob.getUserId());
```

Assert both documents. If the move already publishes the event, omit the manual publish. Verify identity
again on the next action. Use real browser sessions to verify SSE transport, cookies and login.
<!-- end-since -->

## Test Dependencies Without The Plugin

With the MEAK Gradle plugin, the generated-test dependency is automatic. Without the plugin, add the starter explicitly:

`build.gradle`

```groovy
plugins {
    id "java"
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation "dev.meak:meak-boot-starter-test:0.7.4"
}
```

Use this for `@MeakTest`, generated-test style, and JUnit Jupiter. If you only use the lower-level
`IntegrationTestContext` builder and configure JUnit yourself, `dev.meak:meak-test` is enough.

## What To Test Where

Use `meak-test` for fast checks of controller behavior, template rendering, forms, validation, navigation decisions, and
frontlet composition.

Use browser E2E tests when browser behavior itself matters: real CSS layout, asset loading, OpenID Connect redirects,
SSE refresh events, or JavaScript behavior that cannot be represented well by the integration-test DOM.

## Rule

For public behavior, documentation should move toward this standard:

```text
documented API
        |
        +-- copyable Java example
        +-- matching HTML template example
        +-- test or example project that exercises the behavior
```

Not every migrated example is test-backed yet. Treat that as documentation debt, not as an acceptable permanent state.

## What Makes a Good Example

A good MEAK example names the files:

```text
src/main/java/example/products/ProductPage.java
src/main/java/example/products/ProductPage.html
```

It shows the complete public API interaction:

```java
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;

@Page("/products/{id}.html")
class ProductPage {
    private final ProductService productService;

    ProductPage(ProductService productService) {
        this.productService = productService;
    }


    @ModelData
    Product product(@PathVariable("id") long id) {
        return productService.findById(id);
    }
}
```

```html
<h1>${product.name}</h1>
```

It avoids pseudocode for annotation names, template attributes, binding names, and URL shapes.

## Test Coupling

When an API is stable, prefer one of these approaches:

- Put a small executable example under an `examples/` directory and test it.
- Add an integration test that mirrors the documented Java and HTML.
- Extract code blocks from Markdown only if the extraction workflow is reliable enough to maintain.

The first practical default is to write real example files and reference them from docs. Markdown extraction can come
later if it proves useful.

## Change Discipline

When changing public behavior:

- update the implementation
- update or add tests
- update the user docs
- update examples so copied code still works

If the documentation and the tests disagree, treat that as a bug in the project, not as a cosmetic documentation issue.
