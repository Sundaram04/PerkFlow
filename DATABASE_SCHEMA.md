# Database Schema

## PostgreSQL setup

The local development PostgreSQL database is provisioned outside PerkFlow:

- Database: `perkflow_db`
- Application role: `perkflow_app`
- Host and port: `localhost:5432`

The password is supplied through `SPRING_DATASOURCE_PASSWORD` and is not stored in this repository.

## Current entity mapping

`com.perkflow.customer.entity.Customer` maps to table `customers`:

| Java field | Mapping | Constraints |
| --- | --- | --- |
| `id` (`Long`) | Generated primary key | `GenerationType.IDENTITY` |
| `name` (`String`) | Column `name` | Required, maximum length 100 |
| `email` (`String`) | Column `email` | Required, unique, maximum length 254 |
| `version` (`Long`) | Column `version` | Required, default 0; `@Version` optimistic-lock field |

This is the initial persistence mapping used by the customer registration feature. PostgreSQL-backed persistence and registration tests passed in the reported full suite. Customer profile retrieval and update APIs are not implemented.

## Repository and relationship status

`com.perkflow.customer.repository.CustomerRepository` extends `JpaRepository<Customer, Long>`. It adds derived lookups by email and name plus an email existence check; the standard CRUD operations come from `JpaRepository`. Repository integration tests exercise these operations against PostgreSQL and roll back their test transactions.

`Customer` is currently the only domain entity, so no entity relationship is mapped. Relationship implementation is deferred until a real related domain entity is introduced. At that point, the foreign-key owner, fetch behavior (lazy by default), and any cascade behavior should follow the actual domain ownership and lifecycle. No cascade is assumed in advance.

## Schema lifecycle and migrations

`src/main/resources/db/migration/V1__create_customers_table.sql` creates the initial customer table. The existing V2 migration, `V2__add_customer_version.sql`, adds `version BIGINT NOT NULL DEFAULT 0` for optimistic locking. V2's original SQL content is restored from existing commit `4f0dbc7`; neither applied migration is edited. Flyway applies versioned migrations at startup and records them in `flyway_schema_history`.

Hibernate remains configured with `spring.jpa.hibernate.ddl-auto=validate`; Flyway clean remains disabled. Repository and registration tests use rollback transactions. The latest user-run full suite passed 22/22 tests. The Flyway test confirms successful V1/V2 history, current version 2 with no pending migrations, all four columns and their metadata, primary key, and email uniqueness. The persistence and registration contexts also start with Hibernate schema validation enabled. The user confirmed the database's V1/V2 history and `version BIGINT NOT NULL DEFAULT 0` definition.
