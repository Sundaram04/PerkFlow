# PerkFlow

PerkFlow is a Java/Spring learning project for a rewards platform. The long-term product vision includes accounts, simulated transactions, points, rewards, promotions, and notifications. Those business capabilities are not implemented yet.

## Current status

Group 1, Project Foundation & Environment, and Group 2, Database & Persistence, are complete; the reported PostgreSQL-backed Group 2 suite passed 22/22 tests. Group 3 customer APIs are implemented. The user reported local verification for retrieval and profile update; deletion, listing, and hardening tests remain unverified. Flyway V1/V2 are applied with no pending migrations, and Hibernate validates the schema. V2 adds `version BIGINT NOT NULL DEFAULT 0`, paired with JPA `@Version`. Customer endpoints support registration, retrieval by ID, name-only profile update, deletion, and paginated/sorted listing. Authentication and messaging are not implemented.

## Current technologies

- Java release target 21
- Spring Boot 3.5.16
- Maven through the Maven Wrapper (configured distribution 3.9.12)
- Spring Boot Web and Spring Boot Starter Test
- Spring Boot JDBC and the PostgreSQL JDBC driver
- Spring Data JPA starter, which supplies Hibernate as the JPA provider
- `application.properties` and `dev`, `test`, `prod` profiles

See [TECH_STACK.md](TECH_STACK.md) for implemented, planned, and supporting technologies.

## Build, test, and run on Windows

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

The default server port is 8081. Customer routes are rooted at `/api/v1/customers`; the root URL itself is not an application API. Group 2's reported local full suite passed 22 tests with no failures, errors, or skips. Retrieval and profile update verification was reported by the user; remaining Group 3 tests still need local verification. Flyway applies versioned schema migrations at startup; V1 and V2 are applied with no pending migrations. Hibernate validates the mapped schema and does not create or update it. Flyway clean is disabled.

## Local PostgreSQL setup

The application expects a local PostgreSQL server at `localhost:5432`, database `perkflow_db`, and username `perkflow_app`. Create the database and application user using your local PostgreSQL administration process. PerkFlow does not create the database itself; Flyway creates and versions the application tables. Supply the password through `SPRING_DATASOURCE_PASSWORD`; do not put it in a tracked properties file.

PowerShell example (replace the placeholder locally):

```powershell
$env:SPRING_DATASOURCE_PASSWORD = "<local PostgreSQL password>"
.\mvnw.cmd spring-boot:run
Remove-Item Env:SPRING_DATASOURCE_PASSWORD
```

The common datasource URL and username defaults are `jdbc:postgresql://localhost:5432/perkflow_db` and `perkflow_app`. `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` override them. Run the integration tests after setting the password variable:

```powershell
.\mvnw.cmd -Dtest=PostgresConnectivityIntegrationTest test
.\mvnw.cmd -Dtest=CustomerPersistenceIntegrationTest test
.\mvnw.cmd -Dtest=CustomerRepositoryIntegrationTest test
.\mvnw.cmd -Dtest=FlywayMigrationIntegrationTest test
.\mvnw.cmd -Dtest=CustomerRegistrationIntegrationTest test
.\mvnw.cmd -Dtest=CustomerRetrievalIntegrationTest test
.\mvnw.cmd -Dtest=CustomerProfileUpdateIntegrationTest test
.\mvnw.cmd -Dtest=CustomerDeletionIntegrationTest test
.\mvnw.cmd -Dtest=CustomerListingIntegrationTest test
.\mvnw.cmd -Dtest=CustomerServiceTest test
.\mvnw.cmd -Dtest=GlobalExceptionHandlerTest test
.\mvnw.cmd clean test
```

The connectivity test executes `SELECT 1` using `JdbcTemplate`; the JPA tests persist and query `Customer` records using `EntityManager` and `CustomerRepository`. The Flyway test verifies successful V1/V2 history, current version 2 with no pending migrations, and the complete migrated customer schema. Repository tests run in rollback transactions.

Activate an environment profile in PowerShell for the current session:

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
.\mvnw.cmd spring-boot:run
Remove-Item Env:SPRING_PROFILES_ACTIVE
```

Use `test` or `prod` in place of `dev`. The example ports are 8082, 8083, and 8080 respectively; `SERVER_PORT` can override the selected port. Configuration details are in [LEARNING_NOTES.md](LEARNING_NOTES.md).

## Project documents

- [PROJECT_OVERVIEW.md](PROJECT_OVERVIEW.md) — purpose and current scope
- [ARCHITECTURE.md](ARCHITECTURE.md) — implemented architecture
- [API_DOCUMENTATION.md](API_DOCUMENTATION.md) — current API status
- [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) — current persistence status
- [PROGRESS.md](PROGRESS.md) — group/task tracker and verification record
