# 2026-08-11 — Flyway bootstrap: schema now migration-managed, `validate` everywhere

## Summary

Added Flyway to manage the schema (`CLAUDE.md` §5.1), switched `spring.jpa.hibernate.ddl-auto` from `create-drop` (dev) / `update` (prod) to `validate`, wrote the first migration `V1__create_user_and_user_roles_tables.sql` for the `auth` feature's `AppUser` entity, and created `docs/02-database-schema.md` as the schema reference.

The migration work surfaced a **latent pre-existing bug**: `AppUser` maps to `@Table(name = "user")`, but `user` is a PostgreSQL reserved word, and Hibernate's auto-DDL emits the table name unquoted (`create table user (…)`). Postgres rejects that with `syntax error at or near "user"`. Because Hibernate's `hbm2ddl.halt_on_error` defaults to `false`, the failure was logged and swallowed — the `user` table was **never created** by `create-drop`/`update`, and the context-load test passed regardless (only `user_roles` was created, without its FK). The Flyway migration quotes the name (`"user"`), which is the only way this table can be created on Postgres.

Also extracted `@EnableJpaAuditing` from `HealthCareApplication` into `common/config/JpaAuditingConfig.java` (`CLAUDE.md` §14), matching the agreed package-hierarchy doc.

## Files changed

### `pom.xml`

- Added `spring-boot-starter-flyway` + `org.flywaydb:flyway-database-postgresql`. Boot 4.1 ships its auto-configurations in per-starter modules — bare `flyway-core` is not enough; `spring-boot-starter-flyway` pulls in the `spring-boot-flyway` auto-config module (which brings `flyway-core`).

### `src/main/resources/`

- **`application-dev.properties`** — `spring.jpa.hibernate.ddl-auto` `create-drop` → `validate`.
- **`application-prod.properties`** — `spring.jpa.hibernate.ddl-auto` `update` → `validate` (this was also a `CLAUDE.md` §5.1 violation).
- **`db/migration/V1__create_user_and_user_roles_tables.sql`** *(new)* — creates `"user"` (quoted — reserved word) and `user_roles`, matching exactly what Hibernate's physical-naming strategy generates for `AppUser` (extends `BaseEntity`): `id uuid` PK; `email`/`phone` UNIQUE; `password`/`name`; `created_at`/`created_by` NOT NULL; `updated_at` NOT NULL; `updated_by`; `user_roles` with PK `(user_id, role)`, FK to `"user"(id)`, and the `role` CHECK over the four `UserRoles` values. Column/types were captured from Hibernate's own emitted DDL (debug log) rather than guessed.

### `src/main/java/com/elevate/health_care/common/config/`

- **`JpaAuditingConfig.java`** *(new)* — `@Configuration` + `@EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")`, moved off `HealthCareApplication`.

### `src/main/java/com/elevate/health_care/`

- **`HealthCareApplication.java`** — removed the `@EnableJpaAuditing` annotation and its import (now on `JpaAuditingConfig`).

### `docs/`

- **`02-database-schema.md`** *(new)* — migration list, table reference for `user` / `user_roles`, the reserved-word caveat, zero-downtime rules.
- **`README.md`** — added a "Database" section linking `02-database-schema.md`.
- **`01-project-overview.md`** — auditing section now references `JpaAuditingConfig`; "Dependencies added" documents the Flyway starter (and why the Boot 4.1 starter is required); the profile section notes `ddl-auto=validate` everywhere.
- **`04-security.md`** — auditing paragraph updated to reference `JpaAuditingConfig`.
- **`walkthroughs/README.md`** — new index entry.

## API changes

None — no endpoints added/removed/altered.

## Schema changes

- `V1__create_user_and_user_roles_tables.sql`: creates `user` + `user_roles`. Initial schema, so no backward-compatibility question applies.
- **Important** (`CLAUDE.md` §5.1): now that migrations exist, never edit `V1` — a fix ships as `V2`.

## Security impact

None — no endpoint, role, or authorization change. (The `user` table could previously never be created by auto-DDL, meaning `auth` was effectively non-functional as a store; that is now fixed.)

## Configuration

- `spring.jpa.hibernate.ddl-auto=validate` in `application-dev.properties` and `application-prod.properties`.
- No new environment variables.

## Known limitations / follow-up tasks

- **The `user` table name is a reserved word** and must stay quoted (`"user"`) in every future migration. Consider renaming the table to `app_user` (with a `V2` migration + `@Table(name = "app_user")` on `AppUser`) as a follow-up — it removes a whole class of quoting pitfalls. Deferred deliberately because the task asked for a migration matching the existing entity exactly.
  - **Correction (2026-08-11, auth-endpoints step):** quoting in the *migration* was necessary but **not sufficient** — Hibernate still emitted queries as `from user` (unquoted), and Postgres resolves the unquoted `user` token to the keyword, not the table, so `findByEmail`/signup inserts failed at runtime with `column au1_0.id does not exist` even though `ddl-auto=validate` passed (schema validation looks the name up through the metadata catalog and saw the matching table). Fixed in [2026-08-11_auth-endpoints.md](2026-08-11_auth-endpoints.md) by mapping `@Table(name = "\"user\"")` on `AppUser` so Hibernate quotes it in generated SQL.
- **`AuditorAwareImpl` now reads `SecurityContextHolder`** — resolved in [2026-08-11_auth-endpoints.md](2026-08-11_auth-endpoints.md) when the signup/login endpoints landed.
- **Verification note:** this machine's port 5433 is held by an unrelated `asset-db` container, so the repo's `compose.yaml` Postgres can't bind. Later resolved in two steps: `compose.yaml` now maps the Postgres host port to `5434` (this machine's `5433` is taken), and both integration test classes (`AuthFlowIntegrationTest`, `HealthCareApplicationTests`) use Testcontainers Postgres, so `mvnw verify` no longer needs `DATABASE_URL` / compose at all — only a running Docker daemon.
