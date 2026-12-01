# Interview Questions and Answers

These answers describe concepts implemented in the current repository. Database integration verification status is recorded in `PROGRESS.md`.

### Why is the Spring Boot main class in `com.perkflow`?

`@SpringBootApplication` enables component scanning from its package downward. Placing it at the root allows Spring to find application components in `com.perkflow` subpackages.

### What is the role of `SpringApplication.run()`?

It bootstraps Spring Boot, creates the application context, applies auto-configuration, and starts the embedded web server.

### How does a Spring profile affect configuration?

The default profile loads `application.properties`. Activating `dev`, `test`, or `prod` also loads the matching `application-{profile}.properties`, whose values override shared configuration. `SPRING_PROFILES_ACTIVE` selects the profile.

### When would you use `@Value` versus `@ConfigurationProperties`?

`@Value` is suitable for injecting an isolated property. `@ConfigurationProperties` binds related settings under one prefix into a typed object, as `PerkFlowProperties` does for `perkflow.*`.

### How are environment-variable overrides configured?

Spring property placeholders provide environment variables and fallback values, for example `${SERVER_PORT:8081}`. Spring Boot's environment property sources also apply precedence rules among files, environment variables, system properties, and command-line arguments.

### Why use `@RestControllerAdvice` and `@ExceptionHandler`?

They centralize exception handling across MVC controllers. The handler maps specific custom exception types to HTTP statuses and serializes a consistent error response.

### What does `ApiErrorResponse` contain?

It is a Java record containing an `Instant` timestamp, numeric status, standard HTTP reason phrase, message, and request URI path.

### How does PerkFlow avoid returning internal errors to clients?

Known client errors map to their expected 400 or 404 response. Other `Exception` instances return a fixed generic 500 message. Internal exception details are not placed in that response.

### What is the difference between SLF4J and Logback?

SLF4J is the logging API used by application code. Logback is the implementation used by Spring Boot to format and output log events.

### How are Spring MVC errors tested without production endpoints?

`@WebMvcTest` and MockMvc exercise a controller in `src/test` together with the global advice. That controller is not included in production sources.

### What does the Maven Wrapper provide?

It lets contributors invoke the project-configured Maven distribution using `mvnw.cmd` on Windows, without depending on a separately installed Maven version.

### Does the configured Java release prove the app was tested on Java 21?

No. `pom.xml` configures Java release 21, but recorded verification used Java 26.0.1 because that was the available runtime. A Java 21 runtime verification remains outstanding.

### What is the difference between JPA, Hibernate, and Spring Data JPA?

JPA is the Jakarta Persistence API specification. Hibernate is the ORM provider implementing that API. Spring Data JPA adds repository abstractions on top of JPA; `CustomerRepository` extends `JpaRepository<Customer, Long>` for CRUD, derived queries, and paginated reads.

### What is ORM?

Object-relational mapping maps Java objects and fields to relational tables and columns. PerkFlow's `Customer` entity maps to the `customers` table through Jakarta Persistence annotations.

### What is a persistence context?

It is the set of entities managed by an `EntityManager`. Hibernate tracks their identity and changes there and uses it as a first-level cache. `clear()` detaches all managed entities; after that, `find()` reloads them from the database.

### What does `EntityManager.flush()` do?

It synchronizes pending changes in the persistence context to the database by issuing SQL. It does not commit the surrounding transaction.

### What are the four common JPA entity states?

Transient entities are new and untracked; managed entities belong to a persistence context; detached entities have an identity but are not currently tracked; removed entities are marked for deletion. The integration test demonstrates these states with `persist`, `find`, `clear`, `detach`, `remove`, and `flush`.

### How does Hibernate validate the Flyway-managed schema?

The persistence lifecycle test uses the configured PostgreSQL database. Flyway owns schema creation, and Hibernate uses `ddl-auto=validate`; the test does not generate or drop the schema. The reported Group 2 baseline suite had 22 passing tests. The user reported local verification for Group 3 retrieval and profile update; deletion, listing, and hardening test results remain pending.

### How does customer registration handle concurrent duplicate emails?

The service first checks `existsByEmail` for a direct conflict response. It also calls `saveAndFlush()` and inspects nested SQL exceptions for PostgreSQL SQLSTATE `23505`, so a database unique-constraint race is mapped to HTTP 409. Other integrity errors are rethrown.

### Why return DTOs instead of the `Customer` entity?

The controller returns `CustomerResponse` for single-customer operations and `CustomerPageResponse` for listing. This keeps persistence-only fields such as the optimistic-lock `version` out of the API and makes request validation explicit.

### How does the customer list endpoint protect pagination and sorting?

The service builds a Spring Data `PageRequest` and lets PostgreSQL perform paging and sorting. Page numbers start at zero, the default is page 0 with size 10, and size is capped at 100. Only `id`, `name`, and `email` are accepted as sort fields; direction must be `asc` or `desc`.

### Which transaction settings are used for customer operations?

Registration, profile rename/update, and deletion run in transactions. Retrieval by ID and paginated listing use read-only transactions. This keeps writes atomic and signals that read operations do not modify persistent state.
