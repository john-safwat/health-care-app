# 2026-08-08 — JPA auditing `BaseEntity` + retire `TranslationResolver`

## Summary

Two changes landed together:

1. **`common/base/BaseEntity.kt`** — a Kotlin `@MappedSuperclass` that carries the four auditing columns (`CREATED_AT` / `CREATED_BY` / `UPDATED_AT` / `UPDATED_BY`) onto every future `@Entity`. Combined with the existing `@EnableJpaAuditing` + `AuditorAwareImpl`, this gives every feature entity `createdAt` / `updatedAt` / `createdBy` / `updatedBy` for free, without each entity redeclaring the columns. The class is intentionally abstract and empty of business fields — it is a column carrier, not a domain concept.
2. **`common/util/TranslationResolver.kt` + its test were retired.** The helper was added in the [2026-08-08 i18n walkthrough](2026-08-08_i18n-localization-foundation.md) for a domain-data translation pattern that has not been implemented yet (no feature owns translatable content). Deleting the file now keeps the codebase lean; the pattern itself is still documented in [05-localization.md](../05-localization.md) and the test that exercised it is removed alongside the helper it imported.

## Files changed

### `common/base/`

- **`BaseEntity.kt`** *(new)* — abstract `@MappedSuperclass` with `@EntityListeners(AuditingEntityListener::class)`. Four `var` fields (`createdAt`, `createdBy`, `updatedAt`, `updatedBy`) annotated with both the Spring Data JPA auditing annotations (`@CreatedDate`, `@CreatedBy`, `@LastModifiedDate`, `@LastModifiedBy`) and Hibernate's `@CreationTimestamp` / `@UpdateTimestamp` so timestamps are populated even if auditing is misconfigured, and so the column shape is explicit at the schema level. Columns are `nullable` to match the Spring Data auditing contract (the fields are populated *after* `INSERT` by Hibernate on most versions, so a `NOT NULL` constraint with a JDBC-level default is the right schema-layer enforcement — see follow-ups).

  Lombok was deliberately **not** used: the project's [01-project-overview.md §Java / Kotlin coexistence](../01-project-overview.md#java--kotlin-coexistence) explicitly notes that Lombok does not process Kotlin sources. `var` fields expose getters and setters directly in Kotlin.

  The `all-open` Kotlin compiler plugin (see `pom.xml`) opens Kotlin classes for subclassing, which is what Hibernate needs to instantiate the `@MappedSuperclass` subclass via its synthetic no-arg constructor.

### `common/util/`

- **`TranslationResolver.kt`** *(deleted)* — the small generic helper added in [2026-08-08_i18n-localization-foundation.md](2026-08-08_i18n-localization-foundation.md).

### `src/test/java/com/elevate/health_care/common/util/`

- **`TranslationResolverTest.kt`** *(deleted)* — its `import` referenced the removed class and would have failed to compile; deleted alongside it. No replacement test added — there's no behaviour to test until a feature adopts the locale-suffixed-column translation pattern from [05-localization.md](../05-localization.md).

### `docs/`

- **`01-project-overview.md`** — `common/` directory tree updated to show `base/` and drop `util/`. Auditing paragraph now names `BaseEntity` as the column carrier that future entities `extends`. A short note explains why `common/util/` was removed.
- **`walkthroughs/2026-08-08_i18n-localization-foundation.md`** — the `common/util/TranslationResolver.kt` "Files changed" entry now annotates the helper as later-retired, and the "Known limitations" entry references a mapper-level helper instead of the now-missing class.

## API changes

None — no endpoints exist yet. `docs/03-api-reference.md` still doesn't exist (no endpoints yet).

## Schema changes

None at the migration level. Every future `@Entity` that extends `BaseEntity` will gain these four columns automatically:

| Column        | Type         | Nullable (JPA contract) | Populated by                                    |
| ------------- | ------------ | ----------------------- | ----------------------------------------------- |
| `CREATED_AT`  | `timestamptz` | yes (JPA), not-null (DB) | `@CreatedDate` + `@CreationTimestamp`           |
| `CREATED_BY`  | `varchar`     | yes (JPA), not-null (DB) | `@CreatedBy` via `AuditorAwareImpl`             |
| `UPDATED_AT`  | `timestamptz` | yes                      | `@LastModifiedDate` + `@UpdateTimestamp`        |
| `UPDATED_BY`  | `varchar`     | yes                      | `@LastModifiedBy` via `AuditorAwareImpl`        |

Per `CLAUDE.md` §5.3 (zero-downtime migrations) the first Flyway migration that creates a table extending `BaseEntity` must set `NOT NULL DEFAULT` on `CREATED_AT` and `CREATED_BY` at the SQL level, since the JPA auditing fields are populated post-`INSERT` and would otherwise violate a strict `NOT NULL` constraint. The same migration should also set `CURRENT_TIMESTAMP` / a fixed default actor as the `DEFAULT` so old rows from the migration are valid until backfilled.

## Security impact

No new roles, permissions, or PHI-adjacent fields. `BaseEntity` itself does not touch data; it only carries columns. Once `auth` lands and `AuditorAwareImpl` is rewired to read from `SecurityContextHolder` (see [04-security.md](../04-security.md) "Known gaps"), the `CREATED_BY` / `UPDATED_BY` columns will become the foundation of the per-actor audit trail referenced in `CLAUDE.md` §11.

## Configuration

None. No new `application.yml` keys, no new environment variables, no changes to `.env.example`.

## Known limitations / follow-up tasks

- **No entity uses `BaseEntity` yet** (pre-feature scaffold). The first Flyway migration that introduces a feature entity should extend `BaseEntity` and add the `NOT NULL DEFAULT` discipline described under "Schema changes".
- **`createdAt` / `createdBy` are nullable in Kotlin** (`Instant?` / `String?`) because Spring Data JPA auditing populates them *after* the initial `INSERT` on most Hibernate versions. The DB-level `NOT NULL` is the contract; the Kotlin-level nullability is the JPA reflection contract. Do not "tighten" the Kotlin type to non-null without first verifying that Hibernate populates the field before the row is flushed.
- **`AuditorAwareImpl` still returns the fixed string `"System User"`** until `auth` exists. `BaseEntity` is ready for the real actor; only the source of the actor is stubbed.
- **Column name casing:** `CREATED_AT` / `CREATED_BY` / `UPDATED_AT` / `UPDATED_BY` use the project's existing upper-snake-case convention (matches the entity audit columns). Postgres folds unquoted identifiers to lowercase, so Hibernate's quoted identifier strategy will be required to preserve casing — verify the Spring Boot naming strategy is set to `org.springframework.boot.orm.jpa.hibernate.SpringPhysicalNamingStrategy` (the default) and that schema generation / migrations don't quote-strip these.
- **`TranslationResolver.kt` is gone but the locale-suffixed-column pattern is not.** Re-introduce a small helper (or re-derive one inline in a mapper) only when a feature actually owns translatable domain data.
- **IDE warning — "never used":** Kotlin will report `BaseEntity` and its four fields as unused until an `@Entity` subclasses it. This is expected for a `@MappedSuperclass`; do not delete the class on the basis of the warning.
