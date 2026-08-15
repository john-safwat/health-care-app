# 2026-08-15 — Repair Flyway baseline gap: missing `doctor_profiles_specialties`

## Summary
The application failed to boot against the shared server database (`DATABASE_URL` in `.env`) with `Schema validation: missing table [doctor_profiles_specialties]` during Hibernate's `ddl-auto=validate` check. Root cause: `spring.flyway.baseline-on-migrate=true` combined with `spring.flyway.baseline-version=1` (`application.properties`) causes Flyway to *stamp* a baseline row for `V1` on any pre-existing, non-empty database that has no `flyway_schema_history` table yet — without ever executing `V1`'s SQL. `V1__baseline_existing_schema.sql` declares `doctor_profiles_specialties` (the join table backing `DoctorProfile.specialties`, an `@ElementCollection`), and the `2026-08-15_flyway-schema-baseline.md` walkthrough recorded that table as present in the live database at the time `V1` was authored — so it must have been dropped from that specific database sometime after baselining. Because `V1` is skipped as a baseline on that environment, Flyway has no way to ever recreate a table declared only in `V1`.

Added `V11__repair_baseline_missing_tables.sql`, re-issuing every `CREATE TABLE IF NOT EXISTS` statement from `V1` verbatim. Since `IF NOT EXISTS` makes each statement idempotent, this migration is a guaranteed no-op on any database where `V1` genuinely executed (local/fresh/test databases) and backfills whatever a baselined environment is actually missing — closing the whole gap in one migration rather than discovering missing tables one boot-crash at a time.

Per `CLAUDE.md` §5.1, `V1` itself was not edited (it is already applied/baselined in shared environments); this is a new forward-only migration instead.

## Files changed

### Database
- `src/main/resources/db/migration/common/V11__repair_baseline_missing_tables.sql` — new migration, verbatim copy of `V1`'s `CREATE TABLE IF NOT EXISTS` statements (`users`, `user_roles`, `patient_profiles`, `patient_profiles_allergies`, `patient_dependents`, `doctor_profiles`, `doctor_profiles_specialties`, `doctor_credentials`, `clinic_admin_profiles`, `admin_profiles`, `refresh_tokens`).

### Documentation
- `docs/02-database-schema.md` — noted the baseline-skip gotcha and the `V11` repair migration; annotated the `doctor_profiles_specialties` row.
- `docs/walkthroughs/2026-08-15_repair-baseline-missing-tables.md` — this walkthrough.
- `docs/walkthroughs/README.md` — added index entry.

## API changes
None.

## Schema changes
- `V11__repair_baseline_missing_tables.sql`: idempotent (`IF NOT EXISTS`) recreation of all 11 `V1` tables. Backward-compatible by construction — a no-op everywhere the tables already exist, and additive-only where they don't. No column/table removal or rename.

## Security impact
None — no new roles, permissions, or PHI-adjacent fields. Restores the intended shape of an existing PHI-adjacent table (`doctor_profiles_specialties`) rather than introducing one.

## Configuration
None changed. `spring.flyway.baseline-on-migrate=true` / `baseline-version=1` remain as-is — this migration works around their interaction with a partially-diverged baselined database rather than changing the Flyway configuration itself.

## Known limitations or follow-up tasks
- The local docker Postgres (`compose.yaml`, port 5433) was found completely empty during investigation (no tables, no `flyway_schema_history`) and is unrelated to this bug — `spring.docker.compose.enabled=false` means the app always connects to `DATABASE_URL`, never this local container (see `2026-08-14_disable-docker-compose-use-server-db.md`). Direct inspection of the actual affected remote database was not performed as part of this fix (outside this environment's reach); `V11`'s `IF NOT EXISTS` statements make that inspection unnecessary for correctness.
- It remains unknown *how* `doctor_profiles_specialties` was dropped from that database after the `V1` baseline recorded it as present — worth a follow-up if it recurs for another table, since that would suggest something beyond a one-time manual/accidental drop.
