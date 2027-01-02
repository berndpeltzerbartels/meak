# Security

[Documentation map](../../README.md)

MEAK security is role-based. Add `meak-authentication` when pages or actions should require a login. The normal page,
frontlet, action, form, and navigation APIs stay the same.

Check the [release dependency report](https://meak.dev/docs/security/dependencies.html) for the version, date and coverage of the OSV checks.

**The browser can read every field sent to it.** A hidden element does not remove data from a response. For example, return a member summary with a display name and status instead of sending the account entity with private notes or password hashes. This applies to nested objects, form defaults and data returned by actions. [Protect individual records](#protect-individual-records) on the server.

For a **separate login application**, start with [the three-process MEAK IDP setup](#separate-authentication-with-a-meak-idp). For **one portal login shared with remote frontlets**, the [two-process setup](advanced/microfrontend-architecture.md#run-a-remote-frontlet-with-shared-login) suffices when the portal owns the passwords.

`build.gradle` for MEAK Boot:

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.8.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot" // or meak-spring
    implementation "dev.meak:meak-authentication"
}
```

`build.gradle` for Spring:

```groovy
plugins {
    id "java"
    id "org.springframework.boot" version "3.3.0"
    id "io.spring.dependency-management" version "1.1.5"
    id "dev.meak.plugin" version "0.8.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "org.springframework.boot:spring-boot-starter-web"
    implementation "dev.meak:meak-spring"
    implementation "dev.meak:meak-authentication"
}
```

## Protect individual records

For a customer editor, check permissions when loading the customer and again when saving or deleting. Require the appropriate role on the server. For submitted DTOs, use [ownership checks](#ownership-checks) to reject unauthorized actions before they run. Take the caller identity from `@UserId` and the record ID from the submitted parameter. Treat every submitted identifier as untrusted.

For example, a repository update can restrict both keys in the same statement. This fragment assumes a `customers` table with `owner_id`. Bind `ownerId` from the authenticated identity in the service.

```sql
UPDATE customers SET name = {name}
WHERE id = {id} AND owner_id = {ownerId}
```

Use the equivalent predicate for reads. Require exactly one updated row for success. When no accessible record matches, return the application's access failure without disclosing whether the record exists. Do not copy an owner field from the form.

Filter **every** `@ModelData` result on the server, including dropdown choices, counters and secondary lists. A support-only form hidden with `m:if` can still receive its options in a customer's model response. For example, return an empty list for the support ticket selector unless the authenticated user has the support role. In a browser test, inspect the model response as well as the rendered page. Neither should contain another customer's records.

Test three cases with isolated accounts. A user without the required role must be denied even when the action is invoked directly. A user with the role who submits another user's ID must leave that record unchanged. The owner with the role should be able to save. Reload through the repository after each attempt. A hidden button only tests visibility.

## Keep fields on the server

<!-- since:0.8.0 -->
Use a view DTO containing only the data the caller may see. If the same DTO also carries internal values, annotate each protected field or record component with `dev.meak.ServerOnly`. MEAK omits the property entirely from its JSON responses, including nested objects in page models, form defaults and action results.

`AccountPage.java`

```java
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.ServerOnly;

@Page("/account.html")
public class AccountPage {
    public record Account(String displayName, @ServerOnly String internalNote) {}

    @FormData("account")
    public Account account() {
        return new Account("Ada", "Review pending");
    }
}
```

`AccountPage.html`

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd">
<head><title>Account</title></head>
<body>
<form m:binding="account">
    <input m:binding="displayName"/>
</form>
</body>
</html>
```

Only `displayName` reaches the browser. Binding an input to `internalNote` fails `meakValidate`. The same check applies to `<m:input binding="internalNote"/>` inside `<m:form binding="account">`. Dynamically computed property names cannot always be resolved at build time. The serializer applies the rule independently of the template.

MEAK rejects a submitted protected field before invoking the action, even for an explicit JSON `null`. Typed MEAK HTTP endpoints reject such JSON or URL-encoded bodies with HTTP 400. A protected field cannot receive an upload. A submitted DTO is a new instance. Preserve internal values by updating only the allowed fields on a server-loaded object. Always check ownership separately.

The annotation applies to the declared property. Copying its value into a string, map entry, log message or custom response bypasses this protection. Raw request strings and untyped maps have no annotated properties. Validate those inputs explicitly.

## Page And Action Roles

Use `@Authenticated` when a page, frontlet, action method, action parameter, or action DTO requires a login but no named
role. Use
`@Roles` when at least one named application role is required.

`@Authenticated` is a good fit for community areas, profile pages, carts, or applications where a login is enough:

```java
import dev.meak.Authenticated;
import dev.meak.Page;

@Page("/community.html")
@Authenticated
class CommunityPage {
}
```

```java
package example.security;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.Roles;
import dev.meak.UserId;

@Page("/account.html")
@Roles("USER")
class AccountPage {
    private final AdminService adminService;

    AccountPage(AdminService adminService) {
        this.adminService = adminService;
    }


    @ModelData("message")
    String message(@UserId String userId) {
        return "Account for " + userId;
    }

    @Action
    @Roles("ADMIN")
    void rebuildIndex() {
        adminService.rebuildIndex();
    }
}
```

Role checks are hierarchical:

- controller level: login from `@Authenticated`, or at least one role from the controller/frontlet `@Roles`
- method level: login from `@Authenticated`, or at least one role from the method `@Roles`, when present
- parameter/DTO level: login from `@Authenticated` on the parameter or parameter type, or at least one role from a
  `@Roles`-annotated action parameter type, when present

All annotated levels must match. Within one role level, alternatives are allowed.

A missing `@Authenticated` or `@Roles` annotation means public access. A legacy empty `@Roles` annotation still means
authenticated access, but new code should use `@Authenticated` because it states the intent directly.

## Role-based Visibility In Templates

Use `isUserInRole(role)` or `isUserInRoles(role, ...)` in `m:if` when the UI should only show a control to users with
matching roles:

```html
<button m:if="isUserInRole('ADMIN')" m:action="rebuildIndex">Rebuild index</button>
<a m:if="isUserInRoles('SUPPORT', 'ADMIN')" m:page="/support.html">Support</a>
```

`isUserInRoles(...)` accepts either separate role arguments or an array expression:

```html
<button m:if="isUserInRoles(visibleRoles)" m:action="moderate">Moderate</button>
```

This is frontend code. A hidden button is not the same as a protected action, because a user can still call endpoints or
modify browser code. Always put `@Roles` or `@Authenticated` on the controller, frontlet, action method, action
parameter, or DTO that actually requires protection.

## DTO Roles

`@Authenticated` can be put on an individual action parameter when that parameter should only be deserialized for
logged-in
users. `@Roles` belongs on a DTO type used by an action parameter.

```java
import dev.meak.Action;
import dev.meak.Authenticated;
import dev.meak.FormData;

@Action
void rememberReturnUrl(@Authenticated @FormData("returnUrl") String returnUrl) {
    navigationService.remember(returnUrl);
}
```

```java
package example.security;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.Roles;

@Page("/editor.html")
@Roles("USER")
class EditorPage {
    private final ArticleService articleService;

    EditorPage(ArticleService articleService) {
        this.articleService = articleService;
    }


    @Action
    void save(@FormData("article") Article article) {
        articleService.save(article);
    }
}
```

```java
package example.security;

import dev.meak.Roles;

@Roles("DATA_EDITOR")
record Article(String title, String body) {
}
```

The `save` action requires both `USER` and `DATA_EDITOR`: `USER` from the page and `DATA_EDITOR` from the DTO.

## Ownership Checks

Use `@OwnedBy` when submitted form/action data references an object that must belong to the currently authenticated
user. MEAK runs the configured `OwnershipGuard` after the object has been deserialized and before the action method is
called. The guard receives the submitted object and the trusted `UserContext`; the application owns the actual lookup or
policy decision.

`CustomerOwnershipGuard.java`

```java
package example.security;

import dev.meak.OwnershipGuard;
import dev.meak.UserContext;
import dev.meak.context.Component;

@Component
class CustomerOwnershipGuard implements OwnershipGuard<Customer> {

    private final CustomerService customerService;

    CustomerOwnershipGuard(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Override
    public boolean mayAccess(Customer form, UserContext userContext) {
        return customerService.customerBelongsToUser(form.customerId(), userContext.getUserId());
    }
}
```

`CustomerPage.java`

```java
package example.security;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.Roles;

@Page("/customers.html")
@Roles("USER")
class CustomerPage {
    private final CustomerService customerService;

    CustomerPage(CustomerService customerService) {
        this.customerService = customerService;
    }


    @Action
    void save(@FormData("customer") Customer form) {
        customerService.save(form);
    }
}
```

`Customer.java`

```java
package example.security;

import dev.meak.OwnedBy;

@OwnedBy(CustomerOwnershipGuard.class)
record Customer(String customerId, String name) {
}
```

In Spring applications, make the guard a Spring bean, for example with `org.springframework.stereotype.Component`,
instead of `dev.meak.context.Component`.

Ownership violations behave like role violations. The action is not called. In a frontend request MEAK turns the
security failure into the same login redirect flow used by `@Roles` and `@Authenticated`, so the browser opens the login
page with the current page as `redirect_uri`.

`@OwnedBy` can be placed on the DTO class or on the concrete action parameter:

```java
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.OwnedBy;

@Action
void save(@OwnedBy(CustomerOwnershipGuard.class)
          @FormData("customer") Customer form) {
    customerService.save(form);
}
```

Nested objects are checked individually while they are deserialized. If a nested object or field has its own `@OwnedBy`,
that nested object must also pass its guard.

MEAK does not cache ownership decisions. The framework does not know which fields identify the protected resource, and
all other submitted values may legally change. If a guard needs caching, keep that cache inside the application code
where the stable resource id and operation are known.

## Local session lifetime

A local login issues a five-minute access cookie and a thirty-minute refresh cookie.
When the access cookie disappears, a valid local refresh cookie still authenticates
the request. An action can then renew the cookie pair. Reading models, receiving
push updates and reconnecting an SSE stream do not move the deadline.

At the original session deadline MEAK closes the authenticated stream. The browser
checks the current page with its current cookies. A protected page redirects to
login if authentication is gone. A public page remains accessible. A network error
alone does not establish that the session expired. Without an event stream, the
next protected request triggers the check.

## Local Authentication

The default local token keys are temporary. Restarting the server can require another login even when the SQL
accounts and password hashes are still present. Use a persistent `LocalKeyProvider` when sessions must survive
restarts. See [Keep users signed in across restarts](howtos.md#keep-users-signed-in-across-restarts) for a tested Docker setup. All replicas that accept the same tokens must use matching verification keys.

**Signing keys and HTTPS certificates have separate lifecycles.** Renewing the web server certificate does not change MEAK token keys. The built-in keystore and Kubernetes providers read key material at initialization. Select one active signing key, distribute its public key to all verifiers before switching signers and keep previous public keys until existing tokens expire. Restart replicas in stages to load changed files.

The external OpenID Connect client refreshes public keys on demand after five minutes or when it encounters an unknown key ID. Automatic refreshes are limited to one per provider every 30 seconds. When upgrading a distributed installation, upgrade the MEAK identity provider before its clients. Verify a fresh login and token renewal on each client before retiring the previous key.

When upgrading from 0.5.1, users with older local refresh cookies may have to sign in again when their access cookie expires. The new refresh tokens carry an explicit purpose marker.

For a single application with local users, use `meak-local-credentials` for password validation and provide a
`UserAccountService` for account data and roles. The split is intentional: password hashes are managed by
`LocalCredentialService`, while `UserAccountService` maps the authenticated user id to the application's account.

Add one repository implementation. `meak-local-credentials-sql` brings `meak-authentication`, `meak-local-credentials` and `meak-sql`
transitively, stores password hashes in SQL, and uses Argon2id through Password4j:

```groovy
dependencies {
    implementation "dev.meak:meak-local-credentials-sql"
}
```

When an anonymous browser requests an `@Authenticated` page without named roles,
MEAK logs the login requirement at DEBUG. Failed role checks still log at WARN.

Password4j warns when it falls back to its default salt length. To explicitly select
the same 64-byte length for new hashes, add this line to the application's
`src/main/resources/psw4j.properties` (or its existing Password4j configuration):

```properties
global.salt.length=64
```

This setting applies to Password4j throughout the application, including IDP credentials.
Keep any length already selected by your application. MEAK does not install a global
Password4j configuration.

Use MEAK’s `UserAccountImpl` for the standard profile fields and roles. This local example keeps one account in memory.

```java
package example.security;

import dev.meak.auth.UserAccountImpl;
import dev.meak.auth.UserAccountService;
import dev.meak.context.Component;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
class AppUsers implements UserAccountService<UserAccountImpl> {

    private final Map<String, UserAccountImpl> users = Map.of("alice", createAlice());

    @Override
    public Optional<UserAccountImpl> getUserAccount(String userId) {
        return Optional.ofNullable(users.get(userId));
    }

    private static UserAccountImpl createAlice() {
        var user = new UserAccountImpl();
        user.setUserId("alice");
        user.setPreferredUsername("alice");
        user.setRoles(Set.of("USER"));
        return user;
    }

    @Override
    public void saveUserAccount(UserAccountImpl userAccount) {
        throw new UnsupportedOperationException();
    }
}
```

During normal local password login MEAK does not call `saveUserAccount`; throwing `UnsupportedOperationException` makes an
accidental call visible. For external OpenID Connect logins this is different: `saveUserAccount` is part of the
successful
login flow and must not throw.

For Spring, replace the `dev.meak.context.Component` import in `AppUsers.java` with this import.

```java
import org.springframework.stereotype.Component;
```

Applications that do not use the SQL default can implement `LocalCredentialRepository` or replace
`LocalCredentialService` entirely. A replacement service is responsible for secure password storage and verification.

When an unauthenticated user opens a protected page, MEAK returns a `401` response with a `Location` header. The browser
client follows that location and opens the login page. With local authentication the target is:

```text
/login.html?redirect_uri=...
```

After a successful login, MEAK redirects back to the original page.

## Provision the first local admin

Protect the administration page and independently callable actions and frontlets. Use the controller annotation from `dev.meak` on each protected entry point. For example, put the following annotations on the existing page class.

```java
import dev.meak.Page;
import dev.meak.Roles;

@Page("/members.html")
@Roles("ADMIN")
class MembersPage {
    // Keep the existing constructor, model providers and actions here.
}
```

For a single-instance MEAK Boot application with SQL, use the [local authentication dependencies](security.md#local-authentication), a configured persistent data source and its JDBC driver. In the application package use this component **instead of** the in-memory `AppUsers` above. It supplies one account. Membership rows do not grant login rights.

For a local H2 demonstration, keep `dev.meak:meak-h2` and add `dev.meak:meak-local-credentials-sql` to `build.gradle`. There is no `meak.auth.local.enabled` switch. In `src/main/resources/application.properties` use a persistent database. For example, replace `meak.sql.url=jdbc:h2:mem:members;DB_CLOSE_DELAY=-1` with `meak.sql.url=jdbc:h2:file:./data/club`. An in-memory database loses the password when the JVM exits. Keep the data directory private and outside version control.

`src/main/java/example/club/LocalAdmin.java`

```java
package example.club;

import dev.meak.auth.LocalCredentialRepository;
import dev.meak.auth.LocalCredentialService;
import dev.meak.auth.UserAccountImpl;
import dev.meak.auth.UserAccountService;
import dev.meak.context.AppContextInitializedEvent;
import dev.meak.context.Component;
import dev.meak.context.EventListener;
import java.util.Optional;
import java.util.Set;

@Component
class LocalAdmin implements UserAccountService<UserAccountImpl> {
    private static final String ID = "master";
    private final LocalCredentialRepository records;
    private final LocalCredentialService passwords;

    LocalAdmin(LocalCredentialRepository records, LocalCredentialService passwords) {
        this.records = records;
        this.passwords = passwords;
    }

    @EventListener
    public void provision(AppContextInitializedEvent event) {
        if (records.findByUserId(ID).isPresent()) return;
        String initial = System.getenv("CLUB_INITIAL_PASSWORD");
        if (initial == null || initial.isBlank()) {
            throw new IllegalStateException("Supply CLUB_INITIAL_PASSWORD for the first start.");
        }
        passwords.setPassword(ID, initial);
    }

    @Override
    public Optional<UserAccountImpl> getUserAccount(String userId) {
        if (!ID.equals(userId)) return Optional.empty();
        var user = new UserAccountImpl();
        user.setUserId(ID);
        user.setPreferredUsername(ID);
        user.setRoles(Set.of("ADMIN"));
        return Optional.of(user);
    }

    @Override
    public void saveUserAccount(UserAccountImpl user) {
        throw new UnsupportedOperationException("Local login only");
    }
}
```

1. On the first start supply `CLUB_INITIAL_PASSWORD` through your deployment's secret configuration. Keep it out of source, logs and chat. The listener runs after component initialization, when SQL changes have run. The credential service hashes and stores the secret. The example fails startup if the account has no password and the secret is missing.
2. Put `@Roles("ADMIN")` on a page. Open it signed out and log in as `master` using the built-in login page. Check a wrong password first.
3. Remove the initial secret and restart with the same database. Sign in again. The lookup prevents a restart from overwriting the password. For multiple instances, provision on one instance before starting the others. The check and write are separate operations.

This example targets MEAK Boot's `AppContextInitializedEvent`. For Spring, call the same credential services in a controlled provisioning step after schema setup. Only use this account implementation with local authentication. Keep the existing account service if the application already manages users. The [password change flow](howtos.md#change-a-local-password) must verify the caller before replacing a stored password.

**Test access without provisioning real credentials**

For the [members list](howtos.md#filter-a-list-by-status), assume `@Roles("ADMIN")` on `MembersPage` and a `MemberSchema` change set that creates the members table and seeds ID 1. Put the test below in **src/test/java**. Use a separate H2 database in `src/test/resources/application.properties` with `meak.sql.url=jdbc:h2:mem:members;DB_CLOSE_DELAY=-1` and the test database credentials.

Use a focused builder so the startup component does not run in this test. `IntegrationTestContext` uses `openPage` and its builder supplies `withLoggedInUser`. There are no `context.get(url)` or `context.login(...)` methods. Omitting the password simulates the principal without calling `saveUserAccount` or setting a password. Passing a password seeds both services and fails if the local-only service rejects writes.

`src/test/java/example/club/MembersPageTest.java`

```java
package example.club;

import dev.meak.auth.UserAccountImpl;
import dev.meak.context.IntegrationTestContext;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MembersPageTest {
    private IntegrationTestContext.Builder app() {
        return IntegrationTestContext.builder()
                .withSingleton(MembersPage.class)
                .withSingleton(MemberRepository.class)
                .withSingleton(MemberSchema.class);
    }

    @Test
    void guestsSeeLogin() {
        var client = app().build().openPage("/members.html");
        assertTrue(client.getWindow().location.href.contains("/login.html"));
    }

    @Test
    void nonAdminCannotSeeList() {
        var user = new UserAccountImpl();
        user.setUserId("reader");
        user.setRoles(Set.of("USER"));
        var client = app().withLoggedInUser(user).build().openPage("/members.html");
        assertTrue(client.getWindow().location.href.contains("/login.html"));
    }

    @Test
    void adminSeesList() {
        var user = new UserAccountImpl();
        user.setUserId("master");
        user.setRoles(Set.of("ADMIN"));
        var context = app().withLoggedInUser(user).build();
        var doc = context.openPage("/members.html").getDocument();
        assertNotNull(doc.getElementById("row-1"));
    }
}
```

Run `./gradlew meakValidate test`. Separately exercise the real password and restart flow in a browser. The simulated user checks page permissions only.

## Register a local account

Use this example for **self-registration with username and password** on one MEAK Boot server.
It gives every new account the same basic access. Keep administrative roles under server control.
Use one `UserAccountService` for the application. If you already provision an administrator, merge the
lookup rules into that service and reserve the admin ID before accepting registrations.

Start with a Java MEAK Boot SPA using SQL and H2. Add these entries inside `dependencies` in `build.gradle`.

```groovy
implementation 'dev.meak:meak-local-credentials-sql'
```

Keep the H2 module. For a local demo set `meak.sql.url=jdbc:h2:file:./data/accounts` in
`src/main/resources/application.properties` to retain accounts across restarts. Keep the database private.
Use your own root package in place of `example`. Protect the destination page with `@Authenticated`
(`dev.meak.Authenticated`). Here the destination is `/index.html`. Leave the registration page public.

`src/main/java/example/Accounts.java`

```java
package example;

import dev.meak.auth.LocalCredentialRepository;
import dev.meak.auth.LocalCredentialService;
import dev.meak.auth.UserAccountImpl;
import dev.meak.auth.UserAccountService;
import dev.meak.context.Component;
import java.util.Optional;
import java.util.Set;

@Component
class Accounts implements UserAccountService<UserAccountImpl> {
    private final LocalCredentialRepository records;
    private final LocalCredentialService passwords;

    Accounts(LocalCredentialRepository records, LocalCredentialService passwords) {
        this.records = records;
        this.passwords = passwords;
    }

    synchronized boolean register(String id, String password) {
        if (records.findByUserId(id).isPresent()) return false;
        passwords.setPassword(id, password);
        return true;
    }

    @Override
    public Optional<UserAccountImpl> getUserAccount(String id) {
        if (id == null || records.findByUserId(id).isEmpty()) return Optional.empty();
        var user = new UserAccountImpl();
        user.setUserId(id);
        user.setPreferredUsername(id);
        user.setRoles(Set.of("USER"));
        return Optional.of(user);
    }

    @Override
    public void saveUserAccount(UserAccountImpl user) {
        throw new UnsupportedOperationException("Local login only");
    }
}
```

`setPassword` can replace an existing password. The synchronized check protects registrations through
this one singleton in one JVM. For multiple servers, reserve the unique username atomically in a shared
account table before setting credentials. Never accept a role or an existing account ID as authorization.

`src/main/java/example/RegisterPage.java`

```java
package example;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.NullAllowed;
import dev.meak.Page;
import dev.meak.PageResponse;
import dev.meak.QueryParameter;

@Page("/register.html")
class RegisterPage {
    private final Accounts accounts;

    RegisterPage(Accounts accounts) { this.accounts = accounts; }

    public record Registration(String username, String password) {}

    @FormData("account")
    Registration form() { return new Registration("", ""); }

    @Action
    PageResponse register(@FormData("account") Registration form) {
        String id = form.username() == null ? "" : form.username().strip();
        String password = form.password();
        String result;
        if (!id.matches("[A-Za-z0-9_]{3,30}")) result = "name";
        else if (password == null || password.isBlank() || password.length() < 15) result = "password";
        else result = accounts.register(id, password) ? "created" : "taken";
        return new PageResponse(RegisterPage.class).queryParameter("result", result);
    }

    @ModelData("notice")
    String notice(@QueryParameter("result") @NullAllowed String result) {
        return switch (result == null ? "" : result) {
            case "name" -> "Use 3–30 letters, digits or underscores.";
            case "password" -> "Choose a password of at least 15 characters.";
            case "taken" -> "Choose another username.";
            case "created" -> "Account created. Sign in to continue.";
            default -> "";
        };
    }
}
```

`src/main/java/example/RegisterPage.html`

```html
<!DOCTYPE html>
<html lang="en" xmlns:m="https://meak.dev/xsd">
<head><title>Create an account</title></head>
<body>
    <p id="notice" role="status">${notice}</p>
    <m:form binding="account">
        <label for="username">Username</label>
        <input id="username" type="text" m:binding="username" autocomplete="username"/>
        <label for="password">Password</label>
        <input id="password" type="password" m:binding="password" autocomplete="new-password"/>
        <button id="register" m:action="register">Create account</button>
    </m:form>
    <a href="/index.html">Sign in</a>
</body>
</html>
```

Only a fixed display code goes into the URL. Anyone can edit it, so it must never grant access.
Keep per-visitor messages out of controller fields. Controllers can serve several users.
For field-specific messages use [form validation](forms-and-validation.md).

`src/main/resources/login.html` replaces the built-in template. This version is for local password login only.
Keep the hidden state binding. Link to the public registration page with a regular anchor.

```html
<!DOCTYPE html>
<html lang="en" xmlns:m="https://meak.dev/xsd">
<head><title>Sign in</title></head>
<body>
    <form m:binding="login">
        <m:global-messages/>
        <label for="username">Username</label>
        <input id="username" type="text" m:binding="username" autocomplete="username"/>
        <label for="password">Password</label>
        <input id="password" type="password" m:binding="password" autocomplete="current-password"/>
        <input type="hidden" m:binding="state"/>
        <button id="login" type="submit" m:action="login">Sign in</button>
    </form>
    <a href="/register.html">Create an account</a>
</body>
</html>
```

Open the protected page as a guest. Follow the registration link, create a user, try the same ID with a
different password and confirm that only the original password works. Check a second browser for leaked messages.
For an authorization test use `withLoggedInUser(user)`. Exercise real signup and password storage
against a running application. The default test credential service stores passwords in memory independently of SQL.

<!-- since:0.4.0 -->
## Sign out of the current browser

With `meak-authentication`, add a dedicated button to an authenticated page.

```html
<button type="button" m:logout="">Sign out</button>
```

The client posts to `/meak/auth/logout` with `X-Meak-Logout: 1`. A successful response expires both local authentication cookies and the browser navigates to `/`. This leaves external identity provider sessions and other devices signed in. Already copied tokens remain valid until expiry.
<!-- end-since -->

Changing a local password does not revoke existing tokens.

## Custom Login Template

The login page is a normal MEAK template. The only special part is that MEAK already provides the controller, form object,
and action behind it. Add a `login.html` resource to the application classpath to override the framework default
template.

```html
<!DOCTYPE html>
<html xmlns:m="https://meak.dev/xsd" lang="en">
<head><title>Login</title></head>
<body>
<form m:binding="login">
    <h1>Sign in</h1>
    <m:global-messages/>

    <label for="username" m:binding="username" m:error-class="error">Username</label>
    <input m:binding="username" id="username" type="text"/>
    <m:message message-for="username"/>

    <label for="password" m:binding="password" m:error-class="error">Password</label>
    <input m:binding="password" id="password" type="password"/>
    <m:message message-for="password"/>

    <input m:binding="state" type="hidden"/>
    <button m:action="login" type="submit">Login</button>
</form>
</body>
</html>
```

The form binding, field bindings, hidden `state`, and `login` action name belong to the framework contract. The
surrounding markup, labels, layout, CSS classes, and text are application design.

Local login uses normal MEAK validation. When credentials are wrong, the login action is not executed and a global
validation message is returned. Render it with `<m:global-messages/>` inside the `login` form. Field messages and error
highlighting use the same tags and attributes as any other form: `m:message-for`, `m:error-class`,
`m:error-style`, and `m:error-binding`.

`<m:global-messages/>` always renders a list structure when messages exist, even if there is only one message. This
keeps the DOM shape predictable for templates and CSS. If the login page should look like a single alert, style the
generated `ul.error` and `li.error` without bullets.

The built-in login form also uses this list when a sign-in request expires or is invalid. The callback
redirects to a fresh form. An expired request displays `login.state.expired`, while an invalid request
displays `login.state.invalid`. Applications can override these translations in `messages_<language>.properties`.
Custom login pages with `<m:global-messages/>` need no additional controller code. The error parameter
only selects a predefined message. It never authenticates the visitor.

This is also the pattern for reusable application libraries. A library can provide controllers and default templates as
classpath resources, while applications keep the option to replace those templates with resources of the same name. The
login page is simply the built-in example of that mechanism.

When optional login factors are active, the default login page renders their fields automatically. A custom `login.html`
must render the matching field itself. For TOTP, add a field bound to `totpCode` and guard it with `totpLoginEnabled`:

```html
<div m:if="${totpLoginEnabled}">
    <label for="totpCode" m:binding="totpCode" m:error-class="error">Authenticator code</label>
    <input m:binding="totpCode" id="totpCode" type="text" inputmode="numeric" autocomplete="one-time-code"/>
    <m:message message-for="totpCode"/>
</div>
```

If the application also offers external OpenID Connect providers, the login controller exposes `externalIdpIds` and
`externalIdpUrls`. A custom template can render them next to the local login form:

```html
<div m:repeat="idpId:externalIdpIds">
    <a href="${externalIdpUrls[idpId]}">${idpId}</a>
</div>
```

## TOTP Two-Factor Login

Add `meak-totp` when local username/password login should support authenticator-app codes:

```groovy
dependencies {
    implementation "dev.meak:meak-totp"
}
```

The module is optional. If it is present, MEAK validates the application at startup:

- exactly one `TOTPStore` implementation must exist
- `meak.totp.encryption-key` must be configured

The store belongs to the application because only the application knows where user security data should live. MEAK never
hands raw authenticator secrets to the store. It encrypts a generated Base32 secret first and stores only the encrypted
value.

```java
package example.security;

import dev.meak.context.Component;
import dev.meak.totp.TOTPStore;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.ConcurrentHashMap;

@Component
class AppTotpStore implements TOTPStore {

    private final ConcurrentHashMap<String, String> secrets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> acceptedSteps = new ConcurrentHashMap<>();

    @Override
    public Optional<String> getEncryptedSecret(String userId) {
        return Optional.ofNullable(secrets.get(userId));
    }

    @Override
    public void saveEncryptedSecret(String userId, String encryptedSecret) {
        secrets.put(userId, encryptedSecret);
    }

    @Override
    public OptionalLong getLastAcceptedTimeStep(String userId) {
        Long step = acceptedSteps.get(userId);
        return step == null ? OptionalLong.empty() : OptionalLong.of(step);
    }

    @Override
    public void saveLastAcceptedTimeStep(String userId, long timeStep) {
        acceptedSteps.put(userId, timeStep);
    }
}
```

Configure a stable encryption key and, optionally, the issuer shown in authenticator apps:

```properties
meak.totp.encryption-key=replace-with-a-stable-secret-from-your-environment
meak.totp.issuer=Example CRM
```

When a user has no stored TOTP secret, password login stays password-only. When a secret exists, the login validator
requires the `totpCode` field before it creates the local login code. If the store persists the last accepted time step,
MEAK rejects a repeated code from the same 30-second window.

`meak-totp` also contributes an HTTP controller for provisioning:

```text
/meak/totp/qr.svg
```

The endpoint requires an authenticated user. It creates a secret for that user if none exists yet, stores the encrypted
secret through `TOTPStore`, and returns an SVG QR code containing the standard `otpauth://` URI. For an existing enrollment it returns HTTP 409. The setup page also refuses to show an existing QR code again.
Use an explicit enrollment action and let the user scan the code before leaving the page.

`meak-totp` also provides `/totp-setup.html` as a default setup page. It uses the same basic CSS hooks as the default
login page (`container`, `form_container`, `form-group`, `form-control`, `btn`, `btn-primary`) plus TOTP-specific hooks
such as `totp-setup-container`, `totp-setup-form`, `totp-setup-error`, `totp-setup-qr-code`, and
`totp-setup-login-link`. Applications can usually style the built-in page with CSS; add a `totp-setup.html` resource
only
when the page structure itself should be replaced.

## External IDP

External identity providers are supported through OpenID Connect. MEAK uses the provider discovery document at
`/.well-known/openid-configuration`, the authorization code flow, the token endpoint, and the provider JWKS endpoint.
Other login protocols such as SAML are not supported.

Provide one or more `ExternalIDPConfig` instances.

```java
package example.security;

import dev.meak.auth.idp.ExternalIDPConfig;
import dev.meak.context.Component;

@Component
class KeycloakLogin implements ExternalIDPConfig {

    @Override
    public String getIdpId() {
        return "keycloak";
    }

    @Override
    public String getIdpServerUrl() {
        return "http://localhost:8080/realms/meak";
    }

    @Override
    public String getClientId() {
        return "meak-app";
    }

    @Override
    public String getClientSecret() {
        return "change-me";
    }
}
```

For Spring, replace the `dev.meak.context.Component` import in `KeycloakLogin.java` with this import.

```java
import org.springframework.stereotype.Component;
```

If the application has exactly one external IDP and no local login, MEAK redirects directly to that IDP login URL. If the
application has local authentication or multiple external IDPs, MEAK uses `/login.html` so the user can choose or use the
local login form.

`@UserId` receives the OpenID Connect `sub` claim for external providers. That value is usually a stable provider id,
not necessarily the visible login name or email address.

After the callback, MEAK always issues its own local application token. With no custom `UserAccountService`, MEAK uses the
external `sub` as the local user id. If the provider access token is a readable JWT with roles in `realm_access.roles`
or
`resource_access.account.roles`, those roles are copied into the local MEAK token. If the provider token is opaque or
does
not carry application roles, protect pages with `@Authenticated` or provide a `UserAccountService` that maps the
external user
to local roles in `saveUserAccount`.

By default MEAK requests the `openid` scope. Providers may require additional scopes for role claims. Override
`getScope()` in `ExternalIDPConfig` when the provider needs them:

```java
@Override
public String getScope() {
    return "openid roles";
}
```

### Keycloak

For Keycloak, create a realm and a confidential OpenID Connect client. The client must allow this redirect URI:

```text
http://localhost:8080/meak/auth/callback/keycloak
```

Use the actual application origin instead of `http://localhost:8080` and the same provider id that `getIdpId()` returns
instead of `keycloak`.

The Keycloak issuer URL is the realm URL:

```text
http://localhost:8080/realms/meak
```

That is the value for `getIdpServerUrl()`. MEAK reads the discovery document from:

```text
http://localhost:8080/realms/meak/.well-known/openid-configuration
```

For local development, Keycloak can be started in Docker and import a realm on startup. Mount the realm export into
`/opt/keycloak/data/import` and start Keycloak with `start-dev --import-realm`.

Keycloak publishes the standard OpenID Connect discovery document, so `ExternalIDPConfig` is enough. For role-protected
pages, assign realm roles such as `USER` to the Keycloak user and request a scope that includes role claims, for example
`openid roles`.

### Google

Google publishes an OpenID Connect discovery document. Use this issuer URL:

```text
https://accounts.google.com
```

Configure the Google OAuth client as a web application and add the MEAK callback URL as an authorized redirect URI:

```text
http://localhost:8080/meak/auth/callback/google
```

Use the actual application origin instead of `http://localhost:8080` and the same provider id that `getIdpId()` returns
instead of `google`.

Google's token response contains an `id_token`, which is the OpenID Connect identity JWT. The `access_token` is meant
for
Google APIs. MEAK therefore reads the Google `id_token` after the callback and issues its own application token. For a
simple community login, no `UserAccountService` is required: the Google `sub` claim becomes the MEAK user id and the
local
token has no named roles.

Use a `UserAccountService` only when the application wants to store or enrich the Google user, for example for an
approval
workflow, profile data, or application roles. Use the application's own concrete `UserAccount` implementation as the
generic
type. During the callback, MEAK copies Google profile claims from the `id_token` into that object before
`saveUserAccount` is
called.

`saveUserAccount` is called after the external provider has successfully authenticated the user and before MEAK creates
its
own local application token. This is the hook for creating or updating the application's account for that external user:
store profile data, attach approval state, or assign application roles. If the application does not need local user data
at all, leave the `UserAccountService` out. If it provides one, `saveUserAccount` must be able to accept the externally
loaded
user. A no-op implementation is acceptable when the application deliberately keeps no local copy, but throwing an
exception is not: the method is part of the successful external login flow.

```java
package example.security;

import dev.meak.auth.UserAccountImpl;
import dev.meak.auth.UserAccountService;
import dev.meak.context.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
class GoogleUsers implements UserAccountService<UserAccountImpl> {

    private final Map<String, UserAccountImpl> users = new ConcurrentHashMap<>();

    @Override
    public Optional<UserAccountImpl> getUserAccount(String userId) {
        return Optional.ofNullable(users.get(userId));
    }

    @Override
    public void saveUserAccount(UserAccountImpl userAccount) {
        users.put(userAccount.getUserId(), userAccount);
    }
}
```

For a real application, replace the in-memory map with your user database or approval workflow. If the application only
needs a community login, leave the `UserAccountService` out and protect pages with `@Authenticated`. If the application
needs named roles, provide a `UserAccountService` and assign roles in `saveUserAccount`. MEAK calls
`saveUserAccount` during the Google callback before it creates the local MEAK token, so role assignments made there are
part
of the token used for the redirected page.

The client id and client secret from Google are returned by `getClientId()` and `getClientSecret()`. For normal Google
sign-in, request:

```java
@Override
public String getScope() {
    return "openid profile email";
}
```

Google also uses the standard OpenID Connect discovery document.

## Login Variants

### Local Authentication Only

Provide a `LocalCredentialService` and a real `UserAccountService`. The default `LocalCredentialService` is available
through `meak-local-credentials`. When a protected page is opened without a valid login, MEAK redirects to:

```text
/login.html?redirect_uri=...
```

The login page renders the local form. A custom `login.html` only needs the `login` form binding, the `username`,
`password`, and hidden `state` fields, and the `login` action.

### Local Authentication And One External OpenID Connect Provider

Provide a `LocalCredentialService`, a real `UserAccountService`, and one `ExternalIDPConfig`. When a protected page is
opened without a valid login, MEAK still redirects to `/login.html` instead of redirecting directly to the provider.

The login page renders the local form and one provider link. A custom `login.html` should render both the local form and
the `externalIdpIds` / `externalIdpUrls` provider link.

### Local Authentication And Multiple External OpenID Connect Providers

Provide a `LocalCredentialService`, a real `UserAccountService`, and multiple `ExternalIDPConfig` instances. When a
protected page is opened without a valid login, MEAK redirects to `/login.html`.

The login page renders the local form and one link per provider. A custom template should render the local form and loop
over `externalIdpIds`, using `externalIdpUrls[idpId]` as the link target.

### One External OpenID Connect Provider Without Local Authentication

Provide one `ExternalIDPConfig` and no `LocalCredentialService`. MEAK then redirects directly to that provider when a
protected page is opened without a valid login.

`/login.html` is normally skipped in this setup. If it is opened explicitly, the local form is not rendered because the
application has no local credentials service.

### Multiple External OpenID Connect Providers Without Local Authentication

Provide multiple `ExternalIDPConfig` instances and no `LocalCredentialService`. When a protected page is opened without
a
valid login, MEAK redirects to `/login.html` so the user can choose the provider.

The login page renders only provider links. A custom `login.html` must render `externalIdpIds` and `externalIdpUrls`; it
should not show a local username/password form unless the application also provides a `LocalCredentialService`.

`UserAccountService` is optional when the application only uses external providers. MEAK reads the OpenID Connect
`id_token`
after the callback and issues its own local application token. If no `UserAccountService` is present, the OpenID Connect
`sub` claim becomes the MEAK user id. If the provider access token is a readable JWT with roles in `realm_access.roles`
or `resource_access.account.roles`, MEAK copies those roles into the local token. Providers such as Google usually issue
access tokens for their own APIs instead; in that case the local token has no named roles unless the application maps
the account through a `UserAccountService`.

## MEAK As An OpenID Connect Provider

MEAK can also run as an OpenID Connect provider. Use this setup when one application should own authentication and issue
tokens for other applications.

This is useful when authentication is more than a simple password check. For example, an account may need a
pre-registration step, documents may need to be checked, or a human reviewer may need to approve the account before the
user can log in. In that case the IDP application can own the registration and approval workflow. The consuming
applications only need to trust the tokens issued by the MEAK IDP.

It is also useful for SSO across multiple applications. Several MEAK applications, or applications written in other
languages, can use the same MEAK IDP as their OpenID Connect provider. The application-specific login logic stays in one
place, while every client application receives standard access, refresh, and ID tokens.

Another reason is token normalization. The IDP application decides how users are authenticated and which claims are
issued. Client applications then see one predictable token format from the MEAK IDP instead of having to know the
application-specific account model behind it.

To implement a MEAK IDP, add `meak-idp-server` and provide an `IDPService`. The service is responsible for:

- returning user information
- returning access-token and ID-token claims
- registering allowed clients through `IDPClientInfo`

Add one repository implementation to validate user passwords and client secrets. The SQL default is available through
`meak-idp-credentials-sql`; it brings `meak-idp-server`, `meak-idp-credentials` and `meak-sql` transitively.

For a build without plugin version alignment, use this entry in `dependencies`. With the MEAK plugin omit the version suffix.

```groovy
implementation "dev.meak:meak-idp-credentials-sql:0.8.0"
```

In a Spring application, the service can be a Spring bean. In a MEAK Boot application, use a MEAK component instead.

```java
package example.idp;

import dev.meak.auth.AccessTokenClaims;
import dev.meak.auth.IDPClientInfo;
import dev.meak.auth.IDPClientInfoImpl;
import dev.meak.auth.IDPService;
import dev.meak.auth.IDPUserInfo;
import dev.meak.auth.IDPUserInfoImpl;
import dev.meak.auth.IDTokenClaims;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
class AppIDPService implements IDPService {

    private final Map<String, IDPClientInfo> clients = Map.of(
            "orders-app",
            new IDPClientInfoImpl(
                    "orders-app",
                    Set.of("http://localhost:8080/meak/auth/callback/meak-idp")
            )
    );

    @Override
    public Optional<IDPUserInfo> userAccount(String userId) {
        return Optional.of(new IDPUserInfoImpl(userId, "orders-app"));
    }

    @Override
    public Optional<AccessTokenClaims> accessTokenClaims(String userId) {
        var claims = new AccessTokenClaims();
        claims.setUsername(userId);
        claims.setRoles(List.of("USER"));
        return Optional.of(claims);
    }

    @Override
    public Optional<IDTokenClaims> idTokenClaims(String userId) {
        var claims = new IDTokenClaims();
        claims.setPreferredUsername(userId);
        return Optional.of(claims);
    }

    @Override
    public Optional<IDPClientInfo> findClientInfo(String clientId) {
        return Optional.ofNullable(clients.get(clientId));
    }
}
```

`IDPUserInfo` connects the authenticated user to the client application. `IDPClientInfo` registers a client ID and the exact callback URLs that may receive authorization codes. User passwords and client secrets are owned by
`IDPCredentialService`; the default implementation stores Password4j Argon2id hashes through `IDPCredentialRepository`.
The consuming MEAK application uses the matching client id, client secret, and callback URL in its `ExternalIDPConfig`.

`accessTokenClaims` and `idTokenClaims` only need to fill the application-specific claims, such as username, display
name, email, and roles. MEAK fills the technical token fields such as `sub`, `iss`, `iat`, `exp`, `nbf`, and `client_id`
when the token is issued.

The IDP publishes the OpenID Connect discovery document, JWKS, login page, and token endpoint. Client applications then
configure the MEAK IDP like any other external OpenID Connect provider by using `ExternalIDPConfig` and the IDP base URL.

To create or update credentials, inject `IDPCredentialService` and call `setUserPassword` or `setClientSecret`. Do this
from an application setup flow, an admin UI, or a controlled bootstrap component. The service hashes the submitted
secret
before it reaches the repository.

```java
package example.idp;

import dev.meak.auth.IDPCredentialRepository;
import dev.meak.auth.IDPCredentialService;
import dev.meak.context.AppContextInitializedEvent;
import dev.meak.context.Component;
import dev.meak.context.EventListener;
import java.util.Objects;

@Component
class IDPBootstrapCredentials {
    private final IDPCredentialRepository records;
    private final IDPCredentialService credentials;

    IDPBootstrapCredentials(IDPCredentialRepository records, IDPCredentialService credentials) {
        this.records = records;
        this.credentials = credentials;
    }

    @EventListener
    void provision(AppContextInitializedEvent event) {
        if (records.findUserById("alice").isEmpty()) {
            credentials.setUserPassword("alice", Objects.requireNonNull(System.getenv("DEMO_USER_PASSWORD"), "DEMO_USER_PASSWORD"));
        }
        if (records.findClientById("orders-app").isEmpty()) {
            credentials.setClientSecret("orders-app", Objects.requireNonNull(System.getenv("DEMO_CLIENT_SECRET"), "DEMO_CLIENT_SECRET"));
        }
    }
}
```

Set the two demo variables on the first IDP start. The checks above preserve existing credentials across restarts. The client secret also belongs in the configuration of the registered client.

## Separate authentication with a MEAK IDP

Use three processes when credentials should belong to a separate application. The login application runs `meak-idp-server`. The portal is an OpenID Connect client. Sharing cookie keys alone does not turn a login page into an identity provider. Start the IDP first, then the remote application, then the shell. Use the same hostname throughout this local example.

| Process | Local address | Responsibility |
| --- | --- | --- |
| [MEAK IDP](security.md#meak-as-an-openid-connect-provider) | `http://localhost:8082` | Own the user password and registered clients. Allow the exact callback `http://localhost:8080/meak/auth/callback/meak-idp` for `orders-app`. |
| Portal | `http://localhost:8080` | Start login, handle the callback and issue local MEAK cookies. Discover the remote at port 8081. |
| Remote application | `http://localhost:8081` | Verify the portal cookies, enforce roles and serve the frontlet and its event stream. Allow the portal origin. |

Follow [the two-process configuration](advanced/microfrontend-architecture.md#run-a-remote-frontlet-with-shared-login) for discovery and shared local signing keys. The IDP is a separate issuer. Do not list it in `meak.distributed.hosts` just for authentication. In the portal and remote, keep `meak-authentication` (which includes `meak-idp-client`) and omit the local password service and its seeding code for automatic redirection to one provider. Provide the following component in both MEAK Boot applications, adjusting the package.

```java
package example;

import dev.meak.auth.idp.ExternalIDPConfig;
import dev.meak.context.Component;
import java.util.Objects;

@Component
class PortalIdentityProvider implements ExternalIDPConfig {
    @Override public String getIdpId() { return "meak-idp"; }
    @Override public String getIdpServerUrl() { return "http://localhost:8082"; }
    @Override public String getClientId() { return "orders-app"; }
    @Override public String getClientSecret() {
        return Objects.requireNonNull(System.getenv("DEMO_CLIENT_SECRET"), "DEMO_CLIENT_SECRET");
    }
}
```

Open a protected portal page. Sign in at the IDP, check the redirect back to the portal and verify the embedded remote frontlet sees the same user. Repeat in a second browser profile. Trigger a user-specific refresh from the remote frontlet and verify the other profile updates. If the remote initiates its own login, register its exact callback too. Changing the portal port also changes the registered callback and the allowed origin.

## SSO In Distributed MEAK Applications

For two local MEAK Boot processes, see [Run a remote frontlet with shared login](advanced/microfrontend-architecture.md#run-a-remote-frontlet-with-shared-login).

Distributed MEAK applications can share one login across a shell application and remote MEAK runtimes. The browser logs in
at one application, receives the MEAK `access_token` and `refresh_token` cookies, and sends those cookies to the remote
MEAK
runtime when a remote page, frontlet, action, or SSE event stream is used.

After an external OpenID Connect callback, MEAK issues local MEAK tokens. That is intentional: the application can map or
enrich external identities once and then work with one MEAK token shape. In a distributed MEAK application, every
participating MEAK runtime that should accept the same login must therefore be able to validate those local MEAK tokens.
Use a shared `LocalKeyProvider` setup, for example a shared keystore or mounted key material, instead of the default
in-memory development keys.

For MEAK as an IDP, this is the intended setup:

- the shell application uses `meak-authentication` with its included IDP client
- each remote MEAK application also uses `meak-authentication` and configures the same MEAK IDP issuer
- distributed routing comes from `meak-distributed`
- remote hosts are listed in the distributed configuration so MEAK opens remote MEAK requests and remote SSE connections
- participating MEAK applications use shared local token keys so they can validate the MEAK cookies issued by the shell

The remote application does not receive the shell application's server-side state. It receives the same token cookies
and
validates the MEAK token signature locally. Its `ExternalIDPConfig` is still needed when the remote application may start
or renew an external login flow itself.

For Keycloak, use the same principle. Every participating MEAK application must be able to validate the same Keycloak
issuer and then issue or accept local MEAK tokens consistently. If an application should use Keycloak roles directly, the
Keycloak access token must be a JWT with the role claims MEAK expects. Configure redirect URIs for applications that may
initiate login directly.

For different domains, remember normal browser cookie rules. The browser only sends cookies to hosts for which the
cookie
is valid. Same-site local development such as different `localhost` ports works naturally; separate production domains
may require a shared parent domain and matching cookie configuration. If that is not possible, use a central MEAK IDP or
another broker pattern and keep application domains planned around browser cookie rules.

The built-in IDP login flow is still a MEAK login flow backed by `IDPService`. If the IDP application needs a more
complex
interactive process, such as multi-step registration or manual account approval, model that process in the IDP
application and allow credential validation only after the account is ready.
