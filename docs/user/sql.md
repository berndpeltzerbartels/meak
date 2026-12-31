# SQL

[Documentation map](../../README.md)

`meak-sql` provides a small repository layer for applications that want direct SQL instead of a full ORM.

The module is intentionally close to the database model: entities are mapped from rows, repositories are interfaces, and
SQL annotations are used when the generated CRUD methods are not enough.

MEAK SQL is not a persistence context like JPA. Reading a row creates an object, but changing that object never changes
the database by itself, not even inside a transaction. Database writes happen only when repository methods such as
`@Insert`, `@Update`, `@Save`, or `@Delete` are invoked. This keeps write behavior explicit and avoids hidden flushes.

## Dependency

`build.gradle`

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.7.3"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot" // or meak-spring
    implementation "dev.meak:meak-h2"
}
```

When the MEAK Gradle plugin is used, omit the MEAK version as usual.

## Choosing a driver

Configure the JDBC URL and credentials or supply a Spring `DataSource`. Leave out any dialect setting. When executing schema changes, MEAK reads `DatabaseMetaData.getDatabaseProductName()` from the active connection. MySQL has its own dialect. Only an offline SQL preview with `ddl.statements(SqlDialect.POSTGRESQL)` needs an explicit dialect. MEAK passes your repository queries and raw `ddl.sql(...)` statements to the database unchanged by the DDL dialect.

Choose a [database module](dependency-matrix.md#persistence-and-ui-options) for SQL and its driver on either runtime. For a custom JVM driver use `meak-sql` and your own `runtimeOnly` dependency. A custom JDBC driver on the JVM does not imply a supported native build.

### Separate test database

For a Gradle MEAK Boot project with PostgreSQL in production and H2 for tests, add `testRuntimeOnly "dev.meak:meak-h2"` under `dependencies`. Keep production credentials outside the build. In `src/test/resources/application.properties` use:

```properties
meak.sql.url=jdbc:h2:mem:shop_test;DB_CLOSE_DELAY=-1
meak.sql.user=sa
meak.sql.password=
```

Gradle puts test resources ahead of main resources on the test classpath. Check the effective JDBC URL before writing. A connection's `getMetaData().getURL()` should identify `shop_test`. Use a separate database on the production engine to check dialect-specific SQL, locking and migrations. Give test credentials access only to that database. For MongoDB see [MongoDB test setup](mongodb.md#test-database).

## DataSource

In MEAK Boot applications, `meak-sql` creates a simple default `DataSource` when no other `DataSource` exists:

```properties
meak.sql.url=jdbc:h2:file:./data/app
meak.sql.user=sa
meak.sql.password=
meak.sql.driver-class-name=org.h2.Driver
```

When the default `DataSource` is used, `meak.sql.url` is mandatory. If it is missing, application startup fails with
`Property 'meak.sql.url' is required when the default SQL DataSource is used`. The other properties are optional:

| Property | Required | Meaning |
| --- | --- | --- |
| `meak.sql.url` | yes | JDBC URL used by the default `DataSource`. |
| `meak.sql.driver-class-name` | no | JDBC driver class to load explicitly. This is useful when driver auto-registration is not enough. |
| `meak.sql.user` | no | JDBC user name. |
| `meak.sql.username` | no | Alias for `meak.sql.user`. |
| `meak.sql.password` | no | JDBC password. |
| `meak.sql.pool.enabled` | no | Enables the optional HikariCP-backed pool when HikariCP is on the classpath. Defaults to `false`. |

The default implementation is deliberately small and does not pool connections unless pooling is explicitly enabled.
Production applications can provide their own `DataSource`; it automatically replaces the default one.

### Optional Connection Pool

MEAK can create a HikariCP-backed pool when HikariCP is on the application classpath and pooling is enabled:

`build.gradle`

```groovy
plugins {
    id "java"
    id "dev.meak.plugin" version "0.7.3"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation "dev.meak:meak-boot" // or meak-spring
    implementation "dev.meak:meak-postgresql"
    runtimeOnly "com.zaxxer:HikariCP:5.1.0"
}
```

```properties
meak.sql.url=jdbc:postgresql://localhost:5432/app
meak.sql.user=app
meak.sql.password=secret
meak.sql.pool.enabled=true
```

If `meak.sql.pool.enabled=true` is set and HikariCP is missing, startup fails with a clear error message. Missing pool
values use defaults:

```properties
meak.sql.pool.maximum-pool-size=10
meak.sql.pool.minimum-idle=2
meak.sql.pool.connection-timeout=30000
meak.sql.pool.idle-timeout=600000
meak.sql.pool.max-lifetime=1800000
```

Invalid pool values fail fast. `minimum-idle` must not be greater than `maximum-pool-size`, and all numeric pool values
must be greater than zero.

In Spring applications, a Spring-managed `DataSource` is imported into the MEAK context. MEAK does not create a second
`DataSource` in that case.

## DDL Builder And Change Sets

`meak-sql` also contains a small DDL API in `dev.meak.ddl`. It can create and remove portable schema changes for H2,
MariaDB, and PostgreSQL without writing dialect-specific SQL for common table, column, primary-key, index,
unique-constraint, foreign-key, and generated-identity operations. The supported public package is
`dev.meak.ddl`.

For one-off setup code, create a `DDL` object and execute it against the configured `DataSource`:

```java
import dev.meak.ddl.DDL;

import javax.sql.DataSource;

class SchemaSetup {

    void createSchema(DataSource dataSource) {
        var ddl = new DDL(dataSource);
        var customers = ddl.createTable("customers");
        customers.addColumn("id").bigint().generatedIdentity().primaryKey();
        customers.addColumn("name").varchar(100).notNull();
        customers.addColumn("email").varchar(200).unique();
        ddl.execute();
    }
}
```

For application schema evolution, prefer change sets. A change set class is annotated with `@ChangeSet`. Each change
method is annotated with `@Change`, returns `void`, and receives exactly one `DDL` parameter. The change-set id and
change id are persisted and should be treated as stable identifiers.
`@ChangeSet` is a component stereotype for MEAK and Spring applications. There is no need to add `@Component`,
`@Service`, or a Spring component annotation to the same class.
Inside change sets, `createTable(...)` and named indexes are the preferred default because they render plain SQL
statements. The tolerant `createTableIfNotExists(...)` and `.indexIfNotExists("ix_name")` variants remain part of the
API when that matches the target database and migration style. Index names are explicit and mandatory:
`table.addIndex("ix_customers_email", email)` or `customers.addColumn("email").varchar(200).index("ix_customers_email")`.
Use the same name later with `ddl.alterTable("customers").dropIndex("ix_customers_email")`.
Objects created through the builder can also be removed through the builder. For schema evolution, use
`alterTable(...)` to add, rename, change, or drop columns, to rename tables, and to drop generated indexes or
constraints. Functions, procedures, triggers, and other database-specific objects can still be handled through
`sql(...)`; for those objects, dropping and recreating is usually clearer than trying to model every dialect-specific
alter operation.

`BaseSchema.java`

```java
import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;

@ChangeSet("base")
class BaseSchema {

    @Change("001-create-customers")
    void createCustomers(DDL ddl) {
        var customers = ddl.createTable("customers");
        customers.addColumn("id").bigint().generatedIdentity().primaryKey();
        customers.addColumn("name").varchar(100).notNull();
        customers.addColumn("email").varchar(200).unique();
    }
}
```

MEAK discovers these classes at startup. Within a set it runs methods alphabetically by `@Change` ID.
Use zero-padded prefixes such as `001-create` and `002-add-status`. The table `__meak_schema_change` records
each pair of change-set ID and change ID. Set IDs are unique across the application. Different sets can reuse
the same change ID. MEAK skips recorded pairs and fails startup if an executed pair disappears from the application.
Keep both IDs stable and add new changes to migrate existing installations.

<!-- since:0.6.0 -->
### Foreign keys across change sets

MEAK 0.6.0 and later use `dependsOn` with change-set IDs. Classes can stay package-private in separate packages.
For example, the `base` set above creates customers. The following independent set creates products.

`ProductSchema.java`

```java
import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;

@ChangeSet("products")
class ProductSchema {
    @Change("001-create")
    void create(DDL ddl) {
        ddl.createTable("products").addColumn("id").bigint().primaryKey();
    }
}
```

`OrderSchema.java`

```java
import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;

@ChangeSet(value = "orders", dependsOn = {"base", "products"})
class OrderSchema {
    @Change("001-create")
    void create(DDL ddl) {
        var orders = ddl.createTable("orders");
        orders.addColumn("id").bigint().generatedIdentity().primaryKey();
        orders.addColumn("customer_id").bigint().notNull().foreignKey("customers", "id");
        orders.addColumn("product_id").bigint().notNull().foreignKey("products", "id");
    }
}
```

Use the **set ID** in `dependsOn` and the **physical database names** in `foreignKey(table, column)`.
Here `base` creates `customers`. MEAK validates the identifiers and the database checks the reference.
When both tables are defined in the same method, `foreignKey(customers.getColumn("id"))` also checks
the primary key and column types in the builder. A foreign key does not itself order migrations.

Each set waits for all its prerequisites. Multiple sets can depend on the same ID. Among ready sets
the lexicographically smallest ID runs first, regardless of component discovery or array order.
Missing, repeated or blank dependencies and cycles fail before any DDL runs.

Changing dependencies cannot replay or reorder recorded changes. To add a constraint to an existing
table, use a new change with the appropriate `ALTER TABLE` statement for your database.

`CustomerStatusSchema.java` shows the single-dependency form. The new column is nullable for existing rows.

```java
import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;

@ChangeSet(value = "customer-status", dependsOn = "base")
class CustomerStatusSchema {
    @Change("001-add-status")
    void addStatus(DDL ddl) {
        ddl.alterTable("customers").addColumn("status").varchar(20);
    }
}
```
<!-- end-since -->

<!-- since:0.7.1 -->
### Column nullability and conditional unique indexes

Since MEAK 0.7.1, finish an `alterColumn` change with the target type, even when only nullability changes.
Use `nullable()` to allow a missing value. Before switching back with
`ddl.alterTable("accounts").alterColumn("team").notNull().varchar(20)`, fill in all existing nulls.
Omitting both modifiers keeps the previous type-only SQL. MySQL and MariaDB can make the column nullable
when `MODIFY COLUMN` omits `NOT NULL`. Specify the desired nullability explicitly on those databases.

Suppose the existing tables are `accounts(team)` and `sessions(game_id, alias, end_time)`.
A player can reuse an alias after a session ends. Only one active session per game and alias is allowed.
Use non-null key columns for consistent behavior across databases. The filter column must allow nulls.

```java
import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;

@ChangeSet("session-rules")
class SessionRules {
    @Change("001-optional-team")
    void allowUnassignedAccounts(DDL ddl) {
        ddl.alterTable("accounts").alterColumn("team").nullable().varchar(20);
    }

    @Change("002-active-alias")
    void uniqueActiveAlias(DDL ddl) {
        ddl.alterTable("sessions")
                .dropIndexIfExists("uq_sessions_game_id_alias")
                .addUniqueIndexWhereNull("uq_sessions_game_id_alias", "end_time", "game_id", "alias");
    }
}
```

If another change set creates these tables, list its ID in `dependsOn`. The first index argument names
the index, the second names the column tested for `IS NULL`, and the remaining arguments name the key columns.
PostgreSQL and SQL Server use a filtered index. Oracle and MySQL 8.0.13+ use expressions.
H2 and MariaDB add one invisible generated column. Use MEAK's `dropIndex` or `dropIndexIfExists`
with the same index name to remove the index and its helper column.

A failed migration stops startup. MEAK does not record the failed change or run subsequent changes.
Some databases commit individual DDL statements. If duplicate active sessions prevent index creation,
correct the data before restarting. The initial `dropIndexIfExists` also cleans up a leftover H2 helper
when the change runs again.
<!-- end-since -->

## Entity Mapping

Annotate entities with `@Entity`. Field names map directly to column names, and camel-case field names also map to
underscore column names.

```java
import dev.meak.sql.Entity;

@Entity("customers")
record Customer(long id, String firstName, String lastName) {
}
```

Use `@Column` when the database column name does not follow those conventions. Use `@NoColumn` or `transient` for fields
that are not backed by a column. `@NoColumn` is explicit SQL documentation: the property is never read from or written
to SQL, even if a matching column exists. `@Ignore` is still supported as an older equivalent.

Supply names without SQL delimiters in migrations, `@Entity` and `@Column`. For example, use `@Column("order")`.
MEAK adds the database-specific delimiters for common SQL keywords such as `order`, `group` and `date` in generated
SQL. In handwritten SQL, including queries in `@Select` and `@Update`, include the delimiters yourself.

MEAK distinguishes three mapped property kinds:

- SQL-simple values such as strings, numbers, booleans, enums, UUIDs, and date/time values are mapped as normal JDBC
  values.
- `@Entity` fields and `List<EntityType>` fields are mapped as SQL relations through database foreign-key metadata.
- Properties annotated with `@JsonColumn` are mapped to one SQL column containing JSON. Use this for small value objects
  or collections of values that belong to the owning row and should not become their own table.

MEAK does not need an `@Id` annotation or another primary-key marker. MEAK does not generate tables, so the database is
already the source of truth for table structure. Its metadata tells MEAK which columns form the primary key, and that
information does not have to be repeated in Java. Generated `CrudRepository` methods are intentionally limited to
tables with exactly one primary-key column. For composite primary keys, define the needed repository methods explicitly
with `@Select`, `@Insert`, `@Update`, `@Save`, or `@Delete`.

<!-- since:0.4.0 -->
For an identity column, capture the result of `var saved = repository.save(note);`. MEAK returns a new record containing the generated ID. The input record stays unchanged. A mutable entity still receives the generated key in place.
<!-- end-since -->

`@OptionalColumn` marks a property as mapped only when the column exists. It is mainly intended for reusable entities:
for example a library class may expose roles as a JSON column while one application persists them in the same table and
another loads them from a separate role table in its `UserAccountService`.

```java
import dev.meak.auth.UserAccountImpl;
import dev.meak.sql.Entity;

@Entity("employees")
class Employee extends UserAccountImpl {
    long id;
    String password;
}
```

`UserAccountImpl` already marks its OpenID Connect profile fields as optional SQL columns. Its `roles` property is both
`@OptionalColumn` and `@JsonColumn`: if `employees.roles` exists, MEAK reads and writes it as JSON. If the column is
missing, generated `@Insert`, `@Update`, and `@Save` statements omit it and result mapping leaves the property
unchanged.
`userId` is not optional because it is the stable local user id used for authentication tokens. This is intentionally
explicit: `@OptionalColumn` is for cross-project entity reuse, not for hiding ordinary spelling mistakes in column
names.

## Example With Relations

This example maps one customer with many orders. The Java model follows the database model: the `orders.customer_id`
foreign key points to `customers.id`.

Keep relation graphs small and intentional. MEAK does not support lazy loading, and it is usually a better design to load
only the aggregate you actually need. Relations such as invoice and invoice item are natural candidates for one loaded
object graph. Broad models such as `Customer` with every `Order`, every contact, and every secondary object hanging off
it are usually harder to reason about and easier to break. Prefer separate repositories and explicit queries when
objects
are not tightly coupled.

```java
import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;

@ChangeSet("customer-orders")
class CustomerOrdersSchema {

    @Change("001-create-customers-and-orders")
    void createTables(DDL ddl) {
        var customers = ddl.createTable("customers");
        customers.addColumn("id").bigint().primaryKey();
        customers.addColumn("first_name").varchar(100);
        customers.addColumn("last_name").varchar(100);

        var orders = ddl.createTable("orders");
        orders.addColumn("id").bigint().primaryKey();
        orders.addColumn("customer_id").bigint().notNull().foreignKey(customers.getColumn("id"));
        orders.addColumn("total").decimal(12, 2);
    }
}
```

`Customer.java`

```java
import dev.meak.sql.Entity;

import java.util.List;

@Entity("customers")
class Customer {
    long id;
    String firstName;
    String lastName;
    List<Order> orders;
}
```

`Order.java`

```java
import dev.meak.sql.Entity;

import java.math.BigDecimal;

@Entity("orders")
class Order {
    long id;
    BigDecimal total;
}
```

The repository can combine generated CRUD methods with explicit SQL:

```java
import dev.meak.sql.CrudRepository;
import dev.meak.sql.Delete;
import dev.meak.sql.Param;
import dev.meak.sql.Repository;
import dev.meak.sql.Select;
import dev.meak.sql.Update;

import java.util.List;
import java.util.Optional;

@Repository
interface CustomerRepository extends CrudRepository<Customer, Long> {

    @Select("""
            select c.id, c.first_name, c.last_name,
                   o.id as orders_id, o.total as orders_total
            from customers c
            left join orders o on o.customer_id = c.id
            where c.id = {id}
            """)
    Optional<Customer> findWithOrders(@Param("id") long id);

    @Select("select * from customers where last_name = {lastName}")
    List<Customer> findByLastName(@Param("lastName") String lastName);

    @Update("update customers set last_name = {lastName} where id = {id}")
    boolean rename(@Param("id") long id, @Param("lastName") String lastName);

    @Delete("delete from customers where id = {id}")
    int deleteOnlyCustomerRow(@Param("id") long id);
}
```

`findWithOrders` returns one `Customer` whose `orders` list is assembled from the joined rows. The repository inherits
`save` and `delete` from `CrudRepository`. Calling `save(customer)` stores the customer row and then inserts or
updates the order rows, setting `orders.customer_id` from the customer primary key. Calling `delete(customer)`
deletes the object graph from the leaves toward the root so foreign-key constraints are respected.
The explicit `@Delete("...")` method is just a normal SQL statement and does not perform entity cascade handling.

## Repositories

A repository is an interface annotated with `@Repository`. Generic CRUD repositories are available for entities with a
single-column primary key.

```java
import dev.meak.sql.CrudRepository;
import dev.meak.sql.Param;
import dev.meak.sql.Repository;
import dev.meak.sql.Select;
import java.util.List;

@Repository
interface CustomerRepository extends CrudRepository<Customer, Long> {

    @Select("select * from customers where last_name = {lastName}")
    List<Customer> findByLastName(@Param("lastName") String lastName);
}
```

`CrudRepository` provides:

- `findById`
- `findAll`
- `save`
- `delete`
- `deleteById`
- `count`

Custom methods can use `@Select`, `@Insert`, `@Update`, `@Save`, `@Delete`, `@Function`, `@StoredProcedure`, and
`@Transactional`. Named SQL parameters are bound from method parameters annotated with `@Param`. If a method has one
unannotated entity parameter, named placeholders can also refer directly to its properties, for example `{firstName}`.
For annotated entity parameters, use dotted property names such as `{customer.firstName}`.

## Select

To change an existing list, start with [filtering by status](howtos.md#filter-a-list-by-status), [searching and sorting](howtos.md#combine-search-and-sorting) or [pagination](howtos.md#page-through-sql-results). The examples use explicit SQL and a test database.

`@Select` maps query results to one of three return shapes:

- a single value or entity
- `Optional<T>`
- `List<T>` or another collection type

Simple return types are read from the first result column. Entity return types are mapped by column names. Joined rows
can populate nested entity fields and collection fields. For collections, repeated parent columns are collapsed into one
parent object and the child values are collected.

Relationships are resolved through database foreign-key metadata and `@Entity` table names. A collection field such as
`List<Order>` requires the element type to be an entity and the child table to have a foreign key to the parent table.
One-to-one entity fields are supported when the current table has a foreign key to the referenced table. Bidirectional
relations are rejected.

## Insert And Update

`@Insert` and `@Update` can either execute explicit SQL or derive SQL from one entity parameter.

With explicit SQL, parameters can be bound with JDBC `?` placeholders or with named placeholders:

```java
import dev.meak.sql.Insert;
import dev.meak.sql.Param;

@Insert("insert into customers (id, first_name, last_name) values ({id}, {firstName}, {lastName})")
int insert(@Param("id") long id,
           @Param("firstName") String firstName,
           @Param("lastName") String lastName);
```

Entity parameters can be used directly:

```java
import dev.meak.sql.Insert;

@Insert("insert into customers (id, first_name, last_name) values ({id}, {firstName}, {lastName})")
Customer insert(Customer customer);
```

If the annotation value is empty, the method must have exactly one entity parameter. MEAK reads the table metadata and
builds the statement:

```java
import dev.meak.sql.Insert;
import dev.meak.sql.Update;

@Insert
int insert(Customer customer);

@Update
boolean update(Customer customer);
```

For generated primary-key columns, `@Insert` without SQL omits each generated key column whose current value is unset
(`null` for wrapper types, `0` for primitive numeric types), reads the JDBC generated keys, and writes them back to the
entity. This also works when only one part of a composite primary key is generated and the other key values are supplied
by the entity. Explicit SQL statements are not modified this way.

For `@Update`, all non-primary-key columns are written and all primary-key columns are used in the `where` clause. This
works for single-column and composite primary keys.

Valid return values for `@Insert`, `@Update`, `@Save`, and `@Delete` are:

- `void`
- `boolean`, true when at least one row was changed
- an integer number containing the JDBC update count: `byte`, `short`, `int`, `long`, their wrapper types, or
  `BigInteger`
- one of the method parameter types, usually to return the changed entity

When a method returns one of its parameter types, that returned parameter does not need to be referenced by the SQL
statement. If no parameter matches the return type, startup fails with an exception. If the returned parameter is an
entity parameter and the SQL uses its properties, those properties are still bound normally.

## Save

`@Save` has two modes.

Without SQL, `@Save` is metadata-driven. It has exactly one entity parameter. MEAK reads the table primary key from
database metadata, checks whether a row with that key already exists, and then inserts or updates. Single-column and
composite primary keys are supported for the saved root entity.

For generated primary-key columns, unset key values (`null` for wrapper types, `0` for primitive numeric types) mean
that `@Save` inserts without those generated columns, reads the JDBC generated keys, and writes them back to the entity
before saving child collections. If all key values are set, `@Save` checks for an existing row and updates it when
present.

Single entity fields are stored through foreign-key columns on the saved table. Collection fields are saved as child
rows: the parent row is saved first, then each collection element is inserted or updated and receives the parent's
primary key in its foreign-key column.

`@Save` does not delete collection elements that are no longer present in memory. Use `@Delete` or explicit SQL for
delete semantics.

With SQL, `@Save` behaves like a normal modification statement:

```java
import dev.meak.sql.Save;

@Save("insert into customers (id, first_name, last_name) values ({id}, {firstName}, {lastName})")
Customer insert(Customer customer);
```

This form does not inspect foreign-key metadata and does not cascade through object relations.

## Delete

`@Delete` has two modes.

Without SQL, `@Delete` deletes one entity instance:

```java
import dev.meak.sql.Delete;

@Delete
boolean deleteCustomer(Customer customer);
```

MEAK reads primary-key and foreign-key metadata from the database. It deletes child collections from the leaves toward
the
root and then deletes the root row. If a foreign key declares `ON DELETE CASCADE`, MEAK skips the redundant direct delete
for that child table, but still evaluates deeper child relations first because those deeper constraints may not cascade.
For composite primary keys, `@Delete` deletes the root entity by all primary-key columns. Object graph cascade handling
is available for single-column primary-key relations.

With SQL, `@Delete` behaves like `@Insert` or `@Update`:

```java
import dev.meak.sql.Delete;
import dev.meak.sql.Param;

@Delete("delete from customers where id = {id}")
int deleteOnlyCustomerRow(@Param("id") long id);
```

This form does not inspect entity metadata and does not cascade through object relations.

## Transactions

MEAK Boot uses interface-based advice for cross-cutting behavior. It does not modify concrete classes and does not use
bytecode generation. This keeps the runtime simple, fast, easy to debug, and friendly to native-image builds.

**`@Transactional`, like other MEAK AOP annotations, only works when the component has an application interface and is
called through that interface. MEAK intentionally avoids bytecode enhancement.**

MEAK Boot Native registers these advice proxies while building the image. Applications need no proxy configuration of
their own.

`@Transactional` is `dev.meak.sql.Transactional`. It is advice, not a marker that repository handlers inspect directly.
That is important: MEAK can only apply it when it creates an interface proxy. Calling a concrete implementation directly
is
just a normal Java method call and will not open a transaction.

For application code, the most common shape is the Spring-like one: put `@Transactional` on the implementing service
method, but inject and call the service through its interface:

```java
import dev.meak.context.Service;
import dev.meak.sql.Transactional;

@Service
class CustomerServiceImpl implements CustomerService {
    private final CustomerRepository customers;
    private final AuditLogRepository auditLog;

    CustomerServiceImpl(CustomerRepository customers, AuditLogRepository auditLog) {
        this.customers = customers;
        this.auditLog = auditLog;
    }

    @Override
    @Transactional
    public void createCustomer(Customer customer) {
        customers.save(customer);
        auditLog.insert("created customer " + customer.id());
    }
}
```

You may also put the annotation on the interface method:

```java
import dev.meak.sql.Transactional;

interface CustomerService {

    @Transactional
    void createCustomer(Customer customer);
}
```

The same type-level variant also works on the service interface itself.

If every method of a service should run in a transaction, annotate the implementing class:

```java
import dev.meak.context.Service;
import dev.meak.sql.Transactional;

@Transactional
@Service
class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customers;
    private final AuditLogRepository auditLog;

    CustomerServiceImpl(CustomerRepository customers, AuditLogRepository auditLog) {
        this.customers = customers;
        this.auditLog = auditLog;
    }

    @Override
    public void createCustomer(Customer customer) {
        customers.save(customer);
        auditLog.insert("created customer " + customer.id());
    }
}
```

Type-level `@Transactional` applies to all methods called through the proxied interface. In all cases, inject and call
the
service through the interface. Injecting `CustomerServiceImpl` instead of `CustomerService` bypasses interface advice.

The JDBC connection is opened lazily. Entering a transactional method only marks the current request/thread as
transactional. The connection is opened when the first repository method actually needs it.

If the method completes normally, MEAK commits the transaction. If it throws, MEAK rolls it back. Nested transactional
calls join the already active transaction. MEAK intentionally keeps the rule simple: there are no JPA-style rollback
rules for checked versus unchecked exceptions.

`@Transactional` is still available for repository default methods. It is useful when the transaction boundary is truly
a
repository operation:

```java
import dev.meak.sql.Insert;
import dev.meak.sql.Param;
import dev.meak.sql.Repository;
import dev.meak.sql.Transactional;

@Repository
interface CustomerRepository {

    @Insert("insert into customers (id, first_name, last_name) values ({id}, {firstName}, {lastName})")
    int insertCustomer(@Param("id") long id,
                       @Param("firstName") String firstName,
                       @Param("lastName") String lastName);

    @Insert("insert into audit_log (message) values ({message})")
    int insertAuditLog(@Param("message") String message);

    @Transactional
    default void createCustomer(long id, String firstName, String lastName) {
        insertCustomer(id, firstName, lastName);
        insertAuditLog("created customer " + id);
    }
}
```

During an HTTP request, an open transaction is completed automatically when request processing ends:

- normal request completion commits the transaction
- request failure rolls the transaction back
- a failing repository call marks the transaction for rollback even if the exception is caught later

## Functions And Stored Procedures

`@Function` calls a database function. The Java method return value is the function return value:

```java
import dev.meak.sql.Function;
import dev.meak.sql.Param;
import java.math.BigDecimal;

@Function("calculate_discount")
BigDecimal calculateDiscount(@Param("customerId") long customerId);
```

MEAK calls it through JDBC as a callable statement with a function return slot:

```text
{ ? = call calculate_discount(?) }
```

`@StoredProcedure` calls a database procedure. Without an OUT parameter, it behaves like a modifying statement and can
return `void`, `boolean`, a number, or one of the method parameter types:

```java
import dev.meak.sql.Param;
import dev.meak.sql.StoredProcedure;

@StoredProcedure("archive_customer")
int archiveCustomer(@Param("customerId") long customerId);
```

A stored procedure may also expose exactly one OUT parameter as the Java return value. The OUT parameter is declared on
the annotation and is appended after all Java method parameters:

```java
import dev.meak.sql.Param;
import dev.meak.sql.StoredProcedure;
import java.math.BigDecimal;

@StoredProcedure(value = "calculate_discount", out = "discount")
BigDecimal calculateDiscount(@Param("customerId") long customerId);
```

This maps to a callable statement shaped like:

```text
call calculate_discount(?, ?)
```

The first placeholder is the `customerId` IN parameter. The second placeholder is the registered OUT parameter. The
`out` name documents the database procedure parameter and must not duplicate a method `@Param` name.

H2 supports Java functions registered with `CREATE ALIAS`, and these functions can also be called as stored procedures.
However, H2 does not model JDBC OUT parameters like server databases such as PostgreSQL or MariaDB. A procedure call
that registers an OUT parameter can therefore fail on H2 with an invalid parameter-index error. Use `@Function` for H2
aliases that return a value, or test real OUT-parameter procedures with the target DBMS.
