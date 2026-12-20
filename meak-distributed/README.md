# MEAK Distributed

`meak-distributed` adds distributed routing support to MEAK applications.

It is intended for applications where pages and frontlets may be served by different servers, while the browser still
behaves like one coherent MEAK application.

## What The Module Does

The module contributes:

- a `MeakDistributedConfig` contract for the remote host list
- a default `application.properties` based implementation for MEAK Boot and Spring Boot
- a `/meak/distributed/hosts` endpoint that exposes the host list to the browser
- a distributed CORS policy based on that host list

The browser first loads the local `/meak/config`, then asks `/meak/distributed/hosts` for remote hosts. For every listed
remote host it loads the normal `/meak/config` from that host and merges the returned pages and frontlets into the local
client config. Requests for those merged pages and frontlets are then sent to the host they came from.

There are no server-side page or frontlet host mappings in this module. The remote applications describe their own
pages and frontlets through their normal MEAK client config.

## Main API

The central contract is `MeakDistributedConfig`:

```java
import java.util.List;

interface MeakDistributedConfig {
    List<String> getHosts();
}
```

Applications can provide their own implementation when they want full control over host discovery.

## Dependencies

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

Apply the [MEAK Gradle plugin](../docs/user/gradle-plugin.md) in `build.gradle` to manage the MEAK versions.

For standalone MEAK Boot:

```groovy
dependencies {
    implementation "dev.meak:meak-boot"
    implementation "dev.meak:meak-distributed"
}
```

For Spring Boot:

```groovy
dependencies {
    implementation "org.springframework.boot:spring-boot-starter-web"
    implementation "dev.meak:meak-spring"
    implementation "dev.meak:meak-distributed"
}
```

## Default Implementation

The module also contains `PropertiesMeakDistributedConfig`.

This is a `@DefaultComponent`, which means:

- it acts as the fallback implementation shipped by the module
- a normal application `@Component` can replace it
- a Spring bean implementing `MeakDistributedConfig` can replace it as well

So the architectural contract is the interface, not the properties-based implementation.

## Properties Format

If you use the built-in properties-based implementation, it reads a comma-separated list of remote hosts from:

```properties
meak.distributed.hosts=https://shop.example.com,https://catalog.example.com
```

Hosts must include protocol and host, for example `http://localhost:9000` or `https://shop.example.com`.

The host list is interpreted from the point of view of the current runtime:

- in the shell runtime it is the list of remote runtimes whose `/meak/config` should be loaded
- if no separate CORS origins are configured, it is also used as the list of allowed distributed browser origins for CORS

Use `meak.distributed.allowed-origins` when config discovery and CORS are not the same list:

```properties
meak.distributed.hosts=https://shop.example.com,https://catalog.example.com
meak.distributed.allowed-origins=https://app.example.com
```

That means a remote runtime can list other component runtimes as hosts while allowing only the shell origin to call it
from the browser.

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
        return List.of("https://shop.example.com", "https://catalog.example.com");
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
        return () -> List.of("https://shop.example.com", "https://catalog.example.com");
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
        return List.of("https://shop.example.com", "https://catalog.example.com");
    }

    @Override
    public Set<String> getAllowedOrigins() {
        return Set.of("https://app.example.com");
    }
}
```

## Relationship To Other Modules

- `meak-server` provides the no-op same-origin behavior used when `meak-distributed` is not present
- `meak-javascript` performs the actual request routing after merging remote client configs
- `meak-context` provides `@DefaultComponent`

## Testing Status

The module is covered by unit tests for:

- host-list properties
- distributed CORS origins
- the host-list endpoint

Browser-level end-to-end coverage can live in `meak-end-to-end-tests` with separate shell and remote runtimes.

**Java imports** · `dev.meak.context.DefaultComponent`
