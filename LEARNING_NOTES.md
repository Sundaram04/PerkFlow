# Learning Notes

This document summarizes implemented Group 1–3 concepts. Product ideas and later-group technologies are labeled as future work; they are not described as existing features. The user reported local verification for Group 3 retrieval and profile update; local verification of deletion, listing, and Part 5 hardening is pending.

## Group 1 implementation summary

| Task | Objective and concepts | Implementation and decisions | Verification status |
| --- | --- | --- | --- |
| 1. Project Initialization & Foundation | Establish a minimal Java/Spring Boot application, Maven build, wrapper, properties, Git conventions, and initial docs. Concepts: `@SpringBootApplication`, `SpringApplication.run`, component-scan root, Maven starters, and application properties. | Java release 21 and Spring Boot 3.5.16 in `pom.xml`; Web and test starters only; app entry point in `com.perkflow`; Maven Wrapper set to Maven 3.9.12; default port was initially 8080. No business endpoints or persistence. | The committed progress record says the context test/build and startup on port 8080 were verified with Java 26.0.1. Exact original command output is not retained in Git. |
| 2. Configuration Management | Separate shared and environment-specific settings; understand profiles, property precedence, `@Value`, and typed binding. | `application.properties` plus `application-{dev,test,prod}.properties`; defaults/overrides for port and `perkflow.*`; `PerkFlowProperties` record, `@ConfigurationPropertiesScan`, and a test field using `@Value`. Profile ports are 8082/8083/8080; default is 8081. No credentials. | The committed progress record reports profile and override checks. The current context test asserts values and typed binding; this audit reran default, all profiles, and environment overrides successfully. |
| 3. Global Exception Handling | Centralize MVC exception-to-HTTP mapping and keep a consistent error contract. | `GlobalExceptionHandler` uses `@RestControllerAdvice` and `@ExceptionHandler`; custom runtime exceptions map to 404/400, other `Exception` types to a safe generic 500. `ApiErrorResponse` is a record. Test-only MVC routes avoid adding dummy production endpoints. | This audit's MockMvc tests passed for each mapping, required JSON fields, request path, and generic unexpected-error message. |
| 4. Logging | Add useful application events using Spring Boot's built-in logging stack. | SLF4J API with Logback supplied by the Web starter; root/application levels in properties, with profile overrides; startup, WARN client rejection, and ERROR unexpected-exception logs. No file appender or added logging dependency. | Task 4's committed progress says default startup on port 8081 and tests passed. Task 5 added profile logging assertions; this audit reran the suite under each profile and default startup successfully. |
| 5. Testing, Documentation & Final Verification | Review Group 1, check profile logging configuration, and finalize docs. | Context assertions cover logging levels; error tests continue to cover generic response safety; docs describe actual scope and future work. | Commit `ac624d4` records Task 5 and 4 passing tests. This audit repeated clean tests, all profile runs, overrides, default startup, and package verification; outcomes are in `PROGRESS.md`. |

### Commands and task-level verification evidence

- **Task 1:** The original brief prescribed `.\mvnw.cmd clean package` and `.\mvnw.cmd spring-boot:run`; the initial committed `PROGRESS.md` records build/start verification at port 8080, but not the exact invocations or full output. This audit reran `.\mvnw.cmd clean test` and `.\mvnw.cmd spring-boot:run`; a final package run is recorded in the audit tracker.
- **Task 2:** This audit ran `.\mvnw.cmd -q test` once for each `SPRING_PROFILES_ACTIVE` value (`dev`, `test`, `prod`) and with environment overrides set. All runs passed.
- **Task 3:** `.\mvnw.cmd clean test` passed; its three MockMvc tests exercised each exception mapping and payload.
- **Task 4:** The same clean test suite passed, including the profile logging assertions; default `.\mvnw.cmd spring-boot:run` started on port 8081.
- **Task 5:** The audit ran clean tests, each profile test run, the environment override test, default startup, and `git diff --check`. Outcomes are tracked in `PROGRESS.md`.

### Task 1 concepts

`@SpringBootApplication` combines configuration, auto-configuration, and component scanning. Because `PerkFlowApplication` is in `com.perkflow`, component scanning naturally covers that package and descendants. `SpringApplication.run()` creates and runs the application context. Maven starters collect compatible dependencies; the wrapper lets Windows use the repository's configured Maven version without requiring a separately installed Maven.

### Task 2 configuration and precedence

With no active profile, Spring uses the default profile and loads `application.properties`. Setting `SPRING_PROFILES_ACTIVE` to `dev`, `test`, or `prod` loads the matching `application-{profile}.properties`; profile-specific values override shared file values. Environment variables can override placeholders such as `server.port=${SERVER_PORT:8081}` and `perkflow.environment=${PERKFLOW_ENVIRONMENT:default}`. Spring's external property sources include environment variables and command-line arguments; command-line arguments have higher precedence than environment variables. No secret values are stored in repository properties.

`@Value` is convenient for one isolated setting. `@ConfigurationProperties` groups related settings under a prefix into a typed configuration object. `PerkFlowProperties` binds `perkflow.environment` and `perkflow.display-name`.

| Profile | Environment label default | Port default | Root log level | `com.perkflow` log level |
| --- | --- | ---: | --- | --- |
| default | `default` | 8081 | INFO | INFO |
| dev | `development` | 8082 | INFO | DEBUG |
| test | `test` | 8083 | WARN | INFO |
| prod | `production` | 8080 | WARN | INFO |

`SERVER_PORT` is available in each profile. `PERKFLOW_ENVIRONMENT` overrides the environment label. `PERKFLOW_DISPLAY_NAME` overrides the common display name. Development additionally sets `logging.level.org.springframework=WARN`.

### Task 3 exception handling

`@RestControllerAdvice` applies exception-handling methods across Spring MVC controllers. `@ExceptionHandler` selects a handler by exception type. Missing resources map to HTTP 404, invalid client requests to 400, and other `Exception` instances to 500. `ApiErrorResponse` has an `Instant` timestamp, numeric status, reason phrase, message, and request URI. Client-error messages come from their custom exceptions; unexpected failures get a fixed generic message. Stack traces and internal exception details are not returned in the body.

### Task 4 logging

SLF4J is the logging facade used by application code; Logback is the implementation. Spring Boot configures the stack through its starter and reads logger levels from properties. TRACE is very detailed, DEBUG helps diagnose, INFO records important events, WARN records unusual/recoverable conditions, and ERROR records unexpected failures. PerkFlow logs startup at INFO, active profiles at DEBUG, rejected invalid requests at WARN, and unexpected exceptions at ERROR. The error log includes only the exception type, not the exception message or stack trace. Never log secrets or unnecessary personal data.

## Windows commands

Run the default-profile suite and application:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Run the suite under a profile (replace `dev` with `test` or `prod`):

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
.\mvnw.cmd test
Remove-Item Env:SPRING_PROFILES_ACTIVE
```

Exercise environment-variable overrides in the configuration test:

```powershell
$env:SERVER_PORT = "8188"
$env:PERKFLOW_ENVIRONMENT = "override-check"
$env:PERKFLOW_DISPLAY_NAME = "PerkFlow Override Check"
.\mvnw.cmd test
Remove-Item Env:SERVER_PORT, Env:PERKFLOW_ENVIRONMENT, Env:PERKFLOW_DISPLAY_NAME
```

At the end of Group 1, the project had no database or business API routes. Group 2 (Database & Persistence) is complete and verified; its persistence and customer registration work is described below. The latest reported full Group 2 suite passed all 22 tests. Group 3 adds customer service endpoints; retrieval and profile update were reported as locally verified, while later Group 3 parts remain pending verification.

## Group 2, Task 1: PostgreSQL Setup & Database Connectivity

### Concepts and implementation

PostgreSQL is a relational database. The PostgreSQL JDBC driver implements JDBC, the standard Java interface for opening connections and executing SQL against a database. `spring-boot-starter-jdbc` adds Spring JDBC and HikariCP connection-pool support; the `postgresql` driver is runtime-scoped. The resolved versions are Spring Boot JDBC 3.5.16, HikariCP 6.3.3, and PostgreSQL JDBC 42.7.11, all managed by the Spring Boot parent without explicit versions in `pom.xml`.

Spring Boot's datasource auto-configuration reads `spring.datasource.url`, `spring.datasource.username`, and `spring.datasource.password`, creates a `DataSource`, and makes JDBC access available to the application. PerkFlow keeps local URL and username defaults in common `application.properties`; password has no default and must come from `SPRING_DATASOURCE_PASSWORD`. Spring's relaxed binding recognizes the standard `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` environment variables. Database connection settings are common to the current profiles, so no duplicate profile datasource values were added. The local database and role are provisioned outside the app.

`JdbcTemplate` wraps repetitive JDBC work such as obtaining a connection, preparing/executing SQL, mapping results, and releasing resources. `PostgresConnectivityIntegrationTest` injects it and runs `SELECT 1`, expecting integer `1`. The test is a real integration test: Spring creates its datasource and it needs the PostgreSQL server, database, role, and password to be available. No REST endpoint is needed. This task does not add JPA/Hibernate, entities, repositories, migrations, or business tables.

### Local setup and commands

Ensure PostgreSQL is running and the local database `perkflow_db` and role `perkflow_app` exist. Supply the password only in the local process environment. In PowerShell, replace the placeholder with the local password (never commit or share it):

```powershell
$env:SPRING_DATASOURCE_PASSWORD = "<local PostgreSQL password>"
.\mvnw.cmd -Dtest=PostgresConnectivityIntegrationTest test
.\mvnw.cmd clean test
Remove-Item Env:SPRING_DATASOURCE_PASSWORD
```

Optional URL/username overrides:

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5432/perkflow_db"
$env:SPRING_DATASOURCE_USERNAME = "perkflow_app"
```

Task 1 verification is recorded as complete: the committed PostgreSQL connectivity integration test report shows 1 test, 0 failures, 0 errors. Task 2 adds JPA on top of the same PostgreSQL DataSource.

## Group 2, Task 2: JPA & Hibernate Fundamentals

### JPA, Hibernate, and Spring Data JPA

- **JPA (Jakarta Persistence)** is the standard API and set of mapping/lifecycle rules for object-relational persistence in Jakarta applications.
- **Hibernate ORM** is the JPA provider used here. It implements the persistence operations and translates entity state changes into SQL.
- **Spring Data JPA** is a Spring abstraction that can generate repository implementations on top of JPA. Its starter is included, but no repository is created in this task.
- **ORM** maps objects and fields to relational tables and columns. `Customer` maps to `customers`; JPA annotations define its table, generated key, and column constraints.

The resolved dependency tree shows Spring Data JPA 3.5.16 and Hibernate ORM 6.6.53.Final. The Spring Boot parent manages these versions; `pom.xml` does not pin them independently.

`Customer` has a `Long` identifier, required `name` up to 100 characters, required unique `email` up to 254 characters, and a `Long version` field annotated with `@Version`. `@Entity` marks it as persistent; `@Table` names its table; `@Id` marks the primary key; `@GeneratedValue(strategy = IDENTITY)` delegates key generation to the database identity column; and `@Column` sets nullability, uniqueness, and lengths. A protected no-argument constructor allows the persistence provider to instantiate the entity. The later Group 2 Task 5 registration work adds a `renameTo` domain method; no relationships are mapped.

### EntityManager and persistence context

`EntityManager` is the JPA interface for managing entities within a persistence context. The persistence context tracks entity identity and changes and acts as the first-level cache for that unit of work.

The test demonstrates the lifecycle:

1. A newly constructed `Customer` is **transient**; JPA does not track it.
2. `persist()` makes it **managed** by the current persistence context.
3. `flush()` synchronizes pending changes with PostgreSQL. It is not a transaction commit.
4. `clear()` detaches all entities. `find()` then reloads the row, returning a managed instance with the persisted values.
5. `detach()` makes that instance **detached**; further in-memory changes are not tracked automatically.
6. `remove()` marks a managed entity for deletion; `flush()` sends the delete, and a subsequent `find()` returns no row. This is the **removed** state.

At Task 2, the integration test used a test-only `create-drop` setting to demonstrate entity persistence. Group 2 Task 4 replaces that approach: Flyway owns schema creation, and Hibernate now uses `ddl-auto=validate` in the shared application configuration.

### Verification status

The dedicated PostgreSQL-backed JPA lifecycle test passed in the latest full suite: 1 test, 0 failures, 0 errors, 0 skips. It persisted a customer, flushed it, cleared the persistence context, reloaded and checked its values, detached it, then removed it and verified it was absent. The full suite recorded 22 tests, all passing. The Maven process must have `SPRING_DATASOURCE_PASSWORD` available; no credential value belongs in the source tree or chat. See `PROGRESS.md` for per-task results.

## Group 2, Task 3: Spring Data JPA repositories and relationships

`CustomerRepository` is a Spring Data repository interface that extends `JpaRepository<Customer, Long>`. Spring Data supplies standard operations such as `save`, `findById`, `deleteById`, and `flush`; the application does not implement those methods manually. The declared `findByEmail`, `existsByEmail`, and `findByName` methods are derived queries: Spring Data parses their method names and creates the corresponding query from the `Customer` property names. `findByEmail` returns `Optional<Customer>` to represent a missing result explicitly.

The repository integration test uses the real configured PostgreSQL DataSource, unique generated test emails, and a test transaction that rolls back each case. Flyway creates the table before Hibernate validates the mapping. Coverage includes save and generated ID lookup, email lookup, email existence, name lookup, a missing email, and deletion.

No relationship is mapped because `Customer` remains the only domain entity. A future related entity should own its foreign key when the relationship is many-to-one; lazy fetching and no cascade are the starting assumptions, subject to the actual aggregate ownership and lifecycle. The mapping itself is deferred until that domain entity exists.

The latest full suite ran the repository class against the migration-managed PostgreSQL schema: 5 tests, 0 failures, 0 errors, 0 skips. Coverage includes generated IDs, derived email/name queries, existence, absent email, and deletion. Never put the database credential in tracked files.

## Group 2, Task 4: Flyway database migrations

Flyway is the schema versioning and migration tool. V1 at `src/main/resources/db/migration/V1__create_customers_table.sql` creates the customer table. V2 at `V2__add_customer_version.sql` adds `version BIGINT NOT NULL DEFAULT 0`. V2's SQL is restored from existing commit `4f0dbc7` because it is already applied in the user's database. Spring Boot applies pending migrations at startup and records successful versions in `flyway_schema_history`.

V1 creates `customers` with an identity primary key, required name/email fields, and unique email. V2 adds a required version column defaulting to zero. The `@Version` annotation on the matching entity field enables Hibernate optimistic locking. Future schema changes should use a new migration instead of editing an applied migration.

Hibernate's `spring.jpa.hibernate.ddl-auto=validate` checks that the entity mapping agrees with the schema and does not generate DDL. Test-specific `create-drop` overrides were removed so integration tests exercise the migration-owned schema. `spring.flyway.clean-disabled=true` prevents Flyway clean. The migration test verifies both successful versions, current V2 with no pending migrations, and the complete expected schema. The latest local PostgreSQL-backed full suite passed all 22 tests, including this migration test.

## Group 2, Task 5: Customer registration — VERIFIED

`POST /api/v1/customers` accepts a `CustomerRegistrationRequest` and uses `@Valid` to apply `@NotBlank`, `@Email`, and `@Size` constraints. It returns HTTP 201 with a `CustomerResponse`; API responses do not expose the JPA entity.

The controller delegates to `CustomerService`. Its `@Transactional` method checks for an existing email, saves and flushes a new `Customer` through `CustomerRepository`, and maps it to the response DTO. The precheck provides a clear common-case conflict response. The database unique constraint remains necessary because concurrent requests can both pass the precheck. The service maps PostgreSQL unique-violation SQL state `23505` to `ConflictException`, which shared advice maps to HTTP 409. Validation and malformed JSON map to HTTP 400.

The latest full suite passed all 8 `CustomerRegistrationIntegrationTest` cases. It verifies HTTP 201, persisted ID/name/email after a database reload, blank and malformed input, missing fields, malformed JSON, duplicate-email conflict, and both maximum lengths. The 2 `CustomerServiceTest` cases passed for PostgreSQL SQLSTATE `23505` conflict mapping and propagation of unrelated `23502` integrity errors.

The user's local PostgreSQL database has V1 and V2 successfully applied. The latest full suite passed 22/22; Flyway reports current version 2 with no pending migrations, and Hibernate validates the migrated schema.

## Group 3: Customer service APIs — implemented; partial verification reported

### REST boundary, DTOs, and validation

`CustomerController` exposes registration, retrieval, profile update, deletion, and listing under `/api/v1/customers`. Request bodies use `CustomerRegistrationRequest` and `CustomerProfileUpdateRequest`; responses use `CustomerResponse` or `CustomerPageResponse`. Returning DTOs keeps persistence details such as the `@Version` field out of JSON. `@Valid` applies `@NotBlank`, `@Email`, and `@Size` constraints to request records. Registration names and update names are limited to 100 characters; registration email is limited to 254 characters.

### Transactions and persistence behavior

`CustomerService` owns business operations and calls `CustomerRepository`. Registration uses `saveAndFlush()` so it can translate SQLSTATE `23505` from the database unique constraint into a 409 conflict, including a concurrent duplicate that passes the earlier email check. Retrieval and listing use read-only transactions. Rename/profile update and deletion use transactions so managed entity changes and deletes are applied together.

### Database-side pagination and input allowlists

The list service calls `findAll(Pageable)` with `PageRequest`, so the database applies offset, limit, sort, and count. Page numbering starts at zero; defaults are page 0, size 10, sort by `id`, ascending. The service caps size at 100 and accepts only `id`, `name`, and `email` for sorting. Direction accepts `asc` or `desc`, case-insensitively. The `CustomerPageResponse` reports content, current page, page size, total elements, total pages, and first/last flags.

Invalid ranges and unsupported sorting options raise `BadRequestException`. Spring type-conversion failures such as a nonnumeric page are handled by `GlobalExceptionHandler` with the same 400 `ApiErrorResponse` envelope used for malformed JSON and bean-validation failures. Missing customers map to 404, duplicate email to 409, and unexpected exceptions to a generic 500 response that does not expose exception details.

### Test status

Integration and unit tests are present for registration, retrieval, profile update, deletion, listing/pagination/sorting, SQLSTATE conflict mapping, and exception handling. The user reported local verification for retrieval and profile update; no output/counts are recorded here. Deletion, listing, and Part 5 hardening tests have not been reported as run. See `PROGRESS.md` for exact commands and status; no result is inferred for the pending tests.
