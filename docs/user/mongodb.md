# MongoDB

[Documentation map](../../README.md)

`meak-mongodb` provides a small MongoDB integration for MEAK Boot applications and for applications that want to use
MongoDB
without Spring Data.

The module is intentionally modest. It focuses on three things:

- CRUD repositories for document classes
- explicit JSON queries with `@MongoQuery`
- MongoDB change streams through `@MongoWatch`

## Dependency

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

`build.gradle`

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.3.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot" // or meak-spring
    implementation "dev.meak:meak-mongodb"
}
```

When the MEAK Gradle plugin is used, omit the MEAK version as usual. The MongoDB Java driver is brought by `meak-mongodb`;
you do not need to add it separately for normal use.

## Configuration

`meak-mongodb` creates a default `MongoClient` and `MongoDatabase` from properties:

```properties
meak.mongo.connection-string=mongodb://localhost:27017
meak.mongo.database=crm
```

The connection string is optional and defaults to the MongoDB driver's normal local connection. The database name is
required when the default `MongoDatabase` bean is used.

## Test database

For a Gradle MEAK Boot application with `crm` in main resources, create `src/test/resources/application.properties` with a separate MongoDB database. Use an isolated MongoDB instance or credentials restricted to the test database.

```properties
meak.mongo.connection-string=mongodb://localhost:27017
meak.mongo.database=crm_test
```

Use MongoDB for these tests. H2 exercises SQL repositories. Before inserting or deleting any test data, assert `assertEquals("crm_test", database.getName())` on the injected `com.mongodb.client.MongoDatabase`. If this fails, inspect the active configuration and stop before cleanup. Insert a unique sample record, read it back through the repository and delete just that record.

## Documents

Annotate document classes or records with `@MongoDocument`:

```java
import dev.meak.mongodb.MongoDocument;

@MongoDocument("customers")
record Customer(String id, String firstName, String lastName) {
}
```

The field or record component named `id` maps to MongoDB `_id`. Use `@MongoId` when the id has another Java name.

```java
import dev.meak.mongodb.MongoDocument;
import dev.meak.mongodb.MongoField;
import dev.meak.mongodb.MongoId;
import dev.meak.mongodb.MongoIgnore;

@MongoDocument("customers")
class Customer {
    @MongoId
    String customerId;

    @MongoField("first_name")
    String firstName;

    String lastName;

    @MongoIgnore
    String internalNote;
}
```

## Exact numbers

<!-- since:0.3.0 -->
### Support from 0.3.0

MEAK maps `BigDecimal` and `BigInteger` to BSON Decimal128, including parameters in `@MongoQuery`.
Decimal128 supports up to 34 significant decimal digits within its exponent range. Values that would
require rounding fail on conversion. Reading a fractional value into `BigInteger` also fails.
<!-- end-since -->

## Dates and times

MEAK stores these document fields as BSON DateTime values with millisecond precision. Any finer precision is lost on storage. Reads and query parameters use the same UTC convention regardless of the JVM time zone.

- `LocalDate` represents a calendar day. MEAK stores midnight UTC and reads the UTC date.
- `LocalDateTime` stores the given clock time as UTC. Use `Instant` for an event that has already been resolved to a point in time.
- `Instant` represents a point on the UTC timeline.

Use unquoted parameters in `@MongoQuery`. The following repository method includes the start and excludes the end of the interval.

```java
import dev.meak.mongodb.MongoQuery;
import java.time.LocalDateTime;
import java.util.List;

@MongoQuery("{ start: { $gte: ?0, $lt: ?1 } }")
List<Event> findBetween(LocalDateTime start, LocalDateTime end);
```

## Repositories

A repository is an interface annotated with `@MongoRepository` and extending `MongoCrudRepository`.

```java
import dev.meak.mongodb.MongoCrudRepository;
import dev.meak.mongodb.MongoQuery;
import dev.meak.mongodb.MongoRepository;
import java.util.List;

@MongoRepository
interface CustomerRepository extends MongoCrudRepository<Customer, String> {

    @MongoQuery("{ lastName: ?0 }")
    List<Customer> findByLastName(String lastName);
}
```

`MongoCrudRepository` provides:

- `findById`
- `findAll`
- `save`
- `delete`
- `deleteById`
- `count`

`@MongoQuery` takes MongoDB JSON. Positional placeholders such as `?0` are replaced with method arguments. This is
deliberately explicit: MEAK does not try to invent a query language or derive MongoDB queries from method names.

## Change Streams

Declare `@RefreshOnUpdateEvents("customers")` on the page or frontlet that displays customers.
Use `@MongoWatch` to publish that key when the collection changes.

```java
import dev.meak.RefreshEventPublisher;
import dev.meak.context.Component;
import dev.meak.mongodb.MongoChangeEvent;
import dev.meak.mongodb.MongoWatch;

@Component
class CustomerChanges {
    private final RefreshEventPublisher refreshEvents;

    CustomerChanges(RefreshEventPublisher refreshEvents) {
        this.refreshEvents = refreshEvents;
    }

    @MongoWatch(Customer.class)
    void customerChanged(MongoChangeEvent<Customer> event) {
        refreshEvents.publishToAll("customers");
    }
}
```

The method can receive either `MongoChangeEvent<T>` or the changed document type directly:

```java
import dev.meak.mongodb.MongoWatch;

@MongoWatch(Customer.class)
void customerChanged(Customer customer) {
}
```

`MongoChangeEvent` contains the document type, collection name, MongoDB operation name, and the mapped document. The
watcher uses MongoDB's `UPDATE_LOOKUP` mode so update events include the current full document when the server supports
that.

Change streams require MongoDB support for change streams, typically a replica set or compatible managed deployment.
