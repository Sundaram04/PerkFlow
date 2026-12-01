# Project Overview

## Product vision

PerkFlow is a learning and portfolio project for a fintech-inspired rewards platform. The initial project brief describes a future platform where customers could manage accounts, simulate financial transactions, earn and redeem points, review reward and transaction history, explore promotions, and receive notifications. These are planned product capabilities, not implemented features.

The initial brief also names service-oriented architecture and synchronous REST/asynchronous messaging as long-term learning goals. The current repository is a single Spring Boot application and does not implement service-to-service communication or messaging.

## Current implementation

Group 1, Project Foundation & Environment, and Group 2, Database & Persistence, are complete and verified. The latest user-run Group 2 suite passed all 22 tests against PostgreSQL. Group 3 customer APIs are implemented and documented. The user reported local verification of retrieval and profile update; tests for deletion, listing, and hardening remain unverified. Flyway V1/V2 were validated with no pending migrations; Hibernate validates the resulting schema. Implemented capabilities include:

- Spring Boot startup in the `com.perkflow` root package.
- Common and `dev`, `test`, and `prod` properties files with environment-variable overrides.
- Typed binding of `perkflow.*` settings through `PerkFlowProperties`.
- Central exception advice with 400, 404, 409, and generic 500 responses.
- SLF4J logging through the Logback infrastructure supplied by Spring Boot.
- Context/configuration tests and MockMvc tests using a test-only controller.
- PostgreSQL JDBC DataSource configuration and a `JdbcTemplate` connectivity integration test (`SELECT 1`); database verification status is recorded in [PROGRESS.md](PROGRESS.md).
- A `Customer` JPA mapping with `@Version`, `CustomerRepository` with derived queries and pageable reads, Flyway V1/V2 migrations, and customer APIs for registration, retrieval by ID, name-only profile update, deletion, and paginated/sorted listing. Requests use validated DTOs; responses use `CustomerResponse` or `CustomerPageResponse`; duplicate-email conflicts map to HTTP 409.

Customer routes are the current production business APIs. No reward domain model, authentication, or message broker exists. The `Customer` entity is the first persistence mapping, and the Group 3 APIs use the existing schema without adding migrations. The application expects the local database and role to be provisioned outside the app. Group 3's remaining test results are pending local PostgreSQL verification; see [PROGRESS.md](PROGRESS.md). Exact scopes for Groups 4–16 and the project Definition of Done are not recorded in the repository.

## Technology baseline

The project uses Spring Boot 3.5.16 and targets Java release 21. Maven Wrapper is configured for Maven 3.9.12. See [TECH_STACK.md](TECH_STACK.md) for the distinction between implemented and future technologies.
