# Architecture

## Current architecture

PerkFlow is one Spring Boot web application. The main class, `com.perkflow.PerkFlowApplication`, is at the package root and enables component scanning for `com.perkflow` and its subpackages. It also scans `@ConfigurationProperties` classes.

```text
com.perkflow
├── PerkFlowApplication.java       # Spring Boot entry point and startup logs
├── PerkFlowProperties.java        # typed perkflow.* settings
├── customer
│   ├── controller
│   │   └── CustomerController.java # customer registration and CRUD/list routes
│   ├── dto
│   │   ├── CustomerPageResponse.java # list content and page metadata
│   │   ├── CustomerProfileUpdateRequest.java # validated profile update input
│   │   ├── CustomerRegistrationRequest.java # validated registration input
│   │   └── CustomerResponse.java   # customer API response
│   ├── entity
│   │   └── Customer.java          # JPA entity mapping
│   ├── repository
│   │   └── CustomerRepository.java # Spring Data JPA persistence interface
│   └── service
│       └── CustomerService.java   # transactional customer operations
└── exception
    ├── ApiErrorResponse.java      # common API error payload
    ├── BadRequestException.java   # client error type (400)
    ├── ConflictException.java     # conflict type (409)
    ├── ResourceNotFoundException.java # missing resource type (404)
    └── GlobalExceptionHandler.java # controller advice and status mapping
```

Configuration is in `src/main/resources/application.properties` plus `application-dev.properties`, `application-test.properties`, and `application-prod.properties`. Environment variables can override selected values. `CustomerController` is the production HTTP boundary for customer registration, retrieval, update, deletion, and listing. `src/test/java/com/perkflow/exception/TestExceptionController.java` exists only to exercise exception advice with MockMvc and is not included in the production artifact.

When an exception reaches Spring MVC, `GlobalExceptionHandler` creates an `ApiErrorResponse` with timestamp, status, reason phrase, message, and request path. `ResourceNotFoundException` maps to 404, `BadRequestException`, bean-validation failures, malformed JSON, and typed parameter conversion failures map to 400, `ConflictException` maps to 409, and other `Exception` instances receive a generic 500 response. Unexpected failures are logged without returning internal details to the client.

Application code uses SLF4J; Spring Boot's logging starter supplies Logback. Common and profile-specific properties set logging levels. Output uses Spring Boot's default console configuration; there is no custom file appender.

## Database connectivity (Group 2, Task 1)

The application uses Spring Boot JDBC auto-configuration to create a `DataSource` from shared `spring.datasource.*` properties. The PostgreSQL JDBC driver is available at runtime, and `JdbcTemplate` is used for direct SQL. Task 1's Surefire report records a passing `SELECT 1` integration test. The defaults target the locally provisioned `perkflow_db` database and `perkflow_app` user; the password is required from `SPRING_DATASOURCE_PASSWORD`.

## JPA persistence and migrations (Group 2)

Spring Data JPA brings Hibernate as the JPA provider. Hibernate maps `Customer` to the `customers` table. `CustomerRepository` extends `JpaRepository<Customer, Long>` and declares derived queries by email and name and an email existence check. Flyway applies versioned scripts from `classpath:db/migration` before Hibernate initializes. V1 creates the initial table; V2 adds the `version BIGINT NOT NULL DEFAULT 0` column paired with `@Version` on `Customer`. Hibernate uses `ddl-auto=validate` to check the mapping without changing the schema. Flyway clean is disabled. The latest full suite verified V1/V2 history, current migration version 2 with no pending migrations, and Hibernate schema validation.

`Customer` is the only domain entity, so there is no entity relationship yet. Relationship design is deferred until a concrete related entity and its ownership/lifecycle are defined. No speculative associations or cascade rules are added.

## Customer registration (Group 2, Task 5)

`CustomerController` exposes `POST /api/v1/customers`, validates `CustomerRegistrationRequest`, and returns a `CustomerResponse` with HTTP 201. `CustomerService` owns the transactional registration flow and delegates persistence to `CustomerRepository`. It checks for an existing email and also maps PostgreSQL unique-constraint violations to HTTP 409 to cover concurrent registrations. `GlobalExceptionHandler` maps validation/JSON failures to HTTP 400 and conflicts to HTTP 409. The latest full suite passed eight registration integration tests and two focused service tests, covering stored values, maximum lengths, SQLSTATE `23505`, and propagation of unrelated integrity violations.

## Customer service APIs (Group 3 implementation; partial verification reported)

`CustomerController` maps requests to `CustomerService`; the service uses `CustomerRepository` and maps each `Customer` to `CustomerResponse` or `CustomerPageResponse`. The JPA entity is not serialized as an API response. `CustomerRegistrationRequest` validates nonblank name (maximum 100) and email (valid format, maximum 254). `CustomerProfileUpdateRequest` validates a nonblank name (maximum 100). Invalid pagination values are rejected before a `PageRequest` is created: page is zero-based and nonnegative, size is 1–100, `sortBy` is limited to `id`, `name`, or `email`, and direction accepts `asc` or `desc` case-insensitively.

Registration, rename/profile update, and deletion service operations are transactional. Retrieval by ID and customer listing are read-only transactions. Listing delegates pagination, sorting, and total counting to Spring Data JPA through `CustomerRepository.findAll(Pageable)`; it does not load all customers into memory. The page response includes content, current page, page size, total elements, total pages, and first/last flags.

The corresponding integration and exception tests are present in `src/test`. The user reported local verification for retrieval and profile update; no run output or counts are recorded here. Verification of deletion, listing, and the Part 5 quality tests remains pending. See `PROGRESS.md` for the distinction between implementation and verification.

## Not implemented

Authentication, microservice boundaries, REST clients, and asynchronous messaging are not implemented. PerkFlow does not create the PostgreSQL database itself; Flyway manages the application schema through versioned migrations.
