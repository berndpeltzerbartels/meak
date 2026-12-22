# Microfrontend Architecture

[Documentation map](../../../README.md)

Microfrontend Architecture means that a service does not only own business logic and data access; it can also own the
frontend fragment that presents that part of the domain. In MEAK, those fragments are pages and frontlets. A browser
application can therefore be composed from more than one MEAK runtime, for example a shell application that renders the
main page while selected pages or frontlets are served by another process.

Most applications do not need this. The normal mode is same-origin: the page, its frontlets, and all MEAK endpoints come
from the same host.

## Dependencies

Add `meak-distributed` to each participating MEAK application.

Put this block first in `settings.gradle`. If `pluginManagement` already exists, add `mavenCentral()` to its repositories and keep the existing entries.

```groovy
// Temporary: remove this block once the MEAK plugin version is available on the Gradle Plugin Portal.
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}
```

For standalone MEAK Boot:

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.5.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot"
    implementation "dev.meak:meak-distributed"
}
```

For Spring Boot:

```groovy
plugins {
    id "java"
    id "org.springframework.boot" version "3.5.0"
    id "io.spring.dependency-management" version "1.1.7"
    id "dev.meak.plugin" version "0.5.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "org.springframework.boot:spring-boot-starter-web"
    implementation "dev.meak:meak-spring"
    implementation "dev.meak:meak-distributed"
}
```

## Routing Model

Each participating MEAK runtime still exposes its normal `/meak/config`. The shell additionally asks its own runtime for
the distributed host list and then loads `/meak/config` from every listed host. The browser merges those configs.

After merging:

- local pages and frontlets still use same-origin requests
- pages and frontlets from a remote config use that remote host
- page and frontlet ownership comes from the runtime that exposes the config

There are no page or frontlet mappings in `application.properties`.

## Properties Configuration

For simple MEAK Boot and Spring Boot deployments, configure the remote host list in `application.properties`:

```properties
meak.distributed.hosts=https://components.example.com,https://checkout.example.com
```

Hosts must include protocol and host, for example `http://localhost:9000` or `https://checkout.example.com`.

The host list is interpreted from the point of view of the current runtime. In a shell application it lists the remote
runtimes whose `/meak/config` should be loaded. If no separate CORS origins are configured, the same list is also used as
the list of browser origins that may call this runtime.

Use `meak.distributed.allowed-origins` when config discovery and CORS are not the same list. A remote runtime commonly
lists the shell as an allowed origin, even though the shell is not a remote component host for that runtime:

```properties
meak.distributed.hosts=https://components.example.com,https://checkout.example.com
meak.distributed.allowed-origins=https://app.example.com
```

When `meak-distributed` is on the classpath, this property is required unless the application provides its own
`MeakDistributedConfig` implementation.

## Java Configuration

For dynamic MEAK Boot deployments, implement `MeakDistributedConfig` as a normal MEAK component:

```java
import dev.meak.context.Component;
import dev.meak.distributed.MeakDistributedConfig;

import java.util.List;

@Component
class DistributedConfig implements MeakDistributedConfig {

    @Override
    public List<String> getHosts() {
        return List.of("https://components.example.com", "https://checkout.example.com");
    }
}
```

For Spring Boot, provide `MeakDistributedConfig` as a Spring bean:

```java
import dev.meak.distributed.MeakDistributedConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
class DistributedConfiguration {

    @Bean
    MeakDistributedConfig meakDistributedConfig() {
        return () -> List.of("https://components.example.com", "https://checkout.example.com");
    }
}
```

Override `getAllowedOrigins()` when the browser origins allowed by CORS differ from the remote hosts used for config
discovery:

```java
import dev.meak.context.Component;
import dev.meak.distributed.MeakDistributedConfig;

import java.util.List;
import java.util.Set;

@Component
class RemoteDistributedConfig implements MeakDistributedConfig {

    @Override
    public List<String> getHosts() {
        return List.of("https://components.example.com", "https://checkout.example.com");
    }

    @Override
    public Set<String> getAllowedOrigins() {
        return Set.of("https://app.example.com");
    }
}
```

Return stable host values. Future versions may use the same contract for host selection or availability checks.

## Navigation By URL

In same-origin applications, returning a page class or `PageResponse` is often the most convenient navigation style.
In distributed applications, URLs and strings are usually the better boundary between applications. This applies to
pages and frontlets.

The reason is classpath ownership. If an action in the shell application returns a remote page class, the shell
application must have that remote application class on its classpath. That couples the applications at Java level. If
the
action returns a URL string instead, the contract is only the public page URL. The browser resolves that URL to the page
entry in the merged client config and uses the host that provided that page.

```java
import dev.meak.Action;
import dev.meak.Page;

@Page("/cart.html")
class CartPage {

    @Action
    String checkout() {
        return "/checkout.html";
    }
}
```

If `/checkout.html` belongs to the config loaded from `https://checkout.example.com`, rendering and later page actions
for that page go to `https://checkout.example.com`.

Path variables stay part of the concrete URL returned by your action. The remote runtime exposes the normalized page
path in its own config:

```java
import dev.meak.Action;
import dev.meak.Page;

@Page("/cart.html")
class CartPage {

    @Action
    String openProductDetails() {
        return "/product/42/details.html";
    }
}
```

The browser resolves `/product/42/details.html` against the merged page config entry for `/product/*/details.html`.

Use Java class returns or `PageResponse` when the target page belongs to the same application or when you deliberately
share the target page classes. Use strings or `PageUrlResponse` when the target page belongs to another distributed
application and the URL is the intended public contract.

The same idea applies to frontlets. If an action should replace a frontlet that lives in another application, return a
frontlet URL instead of a Java class:

```java
import dev.meak.Action;
import dev.meak.FrontletResponse;

@Action
FrontletResponse openCartSummary() {
    return new FrontletResponse("/cart-summary?mode=compact")
            .targetContainer("header-cart");
}
```

The client resolves `/cart-summary` to the configured frontlet entry from the merged remote config and then uses that
entry's host. The shell application therefore does not need the remote `CartSummaryFrontlet` class on its classpath.
