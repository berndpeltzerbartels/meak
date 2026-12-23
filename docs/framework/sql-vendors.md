# MySQL, Oracle and SQL Server in MEAK 0.6.0

This development guide covers the new modules. The 0.5.1 Initializr does not offer them. Starting with 0.6.0, MySQL has a separate dialect for conditional index creation and removal.

Add `dev.meak:meak-sql`. On the JVM add the driver at runtime. For MEAK Boot Native add the matching module as an implementation dependency alongside `dev.meak:meak-boot-native`. The module brings the driver into the native build.

| Database | JVM driver | Native module |
| --- | --- | --- |
| MySQL 8.4 | `com.mysql:mysql-connector-j:26.10.0` | `dev.meak:meak-boot-native-mysql` |
| Oracle Database 23ai or newer | `com.oracle.database.jdbc:ojdbc17:23.26.4.0.0` | `dev.meak:meak-boot-native-oracle` |
| SQL Server 2022 | `com.microsoft.sqlserver:mssql-jdbc:13.6.3.jre11` | `dev.meak:meak-boot-native-sqlserver` |

Example JDBC URLs for a service named FREEPDB1 and a database named shop

- `jdbc:mysql://db.example.org:3306/shop`
- `jdbc:oracle:thin:@//db.example.org:1521/FREEPDB1`
- `jdbc:sqlserver://db.example.org:1433;databaseName=shop;encrypt=true`

Supply credentials separately. MEAK reads the database product from the connection when executing DDL, including with a Spring-managed data source. No dialect property is required. Write custom repository SQL and raw migrations in the target database's SQL syntax.

Oracle DDL uses SQL BOOLEAN, which requires a recent server. Time-only columns use TIMESTAMP. SQL Server uses BIT for booleans, DATETIME2 for timestamps and NVARCHAR for strings. The SQL Server JDBC driver requires the JDBC call escape for procedures. MEAK adds it when processing a procedure call.

## Repeat the checks

The regular `./gradlew systemTest` suite includes MySQL 8.4 alongside MariaDB and PostgreSQL. MySQL uses its own dialect. For conditional index operations it checks `information_schema.statistics` and runs the generated statements on the same connection.

The two additional tasks below use disposable Testcontainers databases. They are separate from the regular system tests. Run Oracle with Docker available.

```sh
./gradlew :meak-system-tests:oracleTest
```

Use an x86-64 Docker host for SQL Server. Run the following only after accepting the Microsoft SQL Server Developer terms for local development and testing. The test container uses a self-signed certificate. The test-only trust override bypasses server certificate verification.

```sh
ACCEPT_EULA=Y ./gradlew :meak-system-tests:sqlserverTest
```

Each suite covers schema operations and repositories, including generated IDs, date and time mappings, functions and procedures. The native database suite in the separate MEAK Boot Native test project runs these three applications with the task `nativeDatabaseE2e`. SQL Server requires the same opt-in as above. To reproduce a check manually, build an application with the chosen driver module and a change set that creates and seeds a table. Start the same executable twice against the same database. Request the page model after each start and check that the repository returns the seed value. Verify that the change appears once in the history table. On Oracle query the quoted table name `"__meak_schema_change"`.
