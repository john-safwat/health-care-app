# 2026-08-14 — Stop auto-starting local Postgres; always connect to `DATABASE_URL`

## Summary

The app was configured to connect to the shared server database (`.env`'s `DATABASE_URL=jdbc:postgresql://johnsafwat.online:5433/healthcare`), but both `dev` and `prod` profiles had Spring Boot's Docker Compose support enabled (`spring.docker.compose.lifecycle-management=start_and_stop` + `spring.docker.compose.file=compose.yaml`). On every boot this auto-started the local Postgres container defined in `compose.yaml` and Spring Boot created `JdbcConnectionDetails` beans from that running container — those beans take priority over `spring.datasource.url`, so the app silently connected to the local container instead of the server regardless of `DATABASE_URL`. Disabled Docker Compose support in both profiles so the configured `DATABASE_URL` is always what the app connects to.

While verifying the fix with a real boot against the server, `dev`'s `spring.jpa.hibernate.ddl-auto=create-drop` dropped and recreated every table on the shared server database (confirmed empty/test data at the time, no data lost). Since `dev` now points at the same shared server DB as `prod` instead of a disposable local container, `create-drop` is no longer safe for it — changed to `update` to match `prod`.

## Files changed

- `src/main/resources/application-dev.properties`:
  - Replaced `spring.docker.compose.lifecycle-management` / `spring.docker.compose.file` with `spring.docker.compose.enabled=false`.
  - `spring.jpa.hibernate.ddl-auto` changed from `create-drop` to `update`.
- `src/main/resources/application-prod.properties` — replaced `spring.docker.compose.lifecycle-management` / `spring.docker.compose.file` with `spring.docker.compose.enabled=false` (this profile shouldn't have referenced `compose.yaml` at all per `CLAUDE.md` §4 — local-only file).

## API changes

None.

## Schema changes

None (no migration files — Hibernate `ddl-auto` still owns schema shape per current, pre-Flyway state).

## Security impact

None — no auth/PHI-adjacent change. Reduces risk of accidentally writing to/reading from a stale local database while believing you're on the shared server, and removes the risk of `dev` boots silently dropping tables on a shared server DB.

## Configuration

- `spring.docker.compose.enabled=false` added to both `application-dev.properties` and `application-prod.properties`.
- `spring.jpa.hibernate.ddl-auto=update` in `application-dev.properties` (was `create-drop`).
- No `.env` / `.env.example` changes — `DATABASE_URL` was already correctly pointed at the server.

## Known limitations / follow-up

- `compose.yaml` still exists for anyone who wants to spin up a local Postgres by hand (`docker compose up`) and point `DATABASE_URL` at `localhost:5433` themselves — it's just no longer auto-managed by Spring Boot.
- `.env` has no `SPRING_PROFILES_ACTIVE` set, so the app defaults to the `dev` profile (`application.properties`) unless overridden. Not changed here — flagged in case the server deployment expects `prod`.
- Verified live: booting with `dev` profile against `.env`'s `DATABASE_URL` connects Hikari/Hibernate to `jdbc:postgresql://johnsafwat.online:5433/healthcare` (confirmed in logs), not a local container.
