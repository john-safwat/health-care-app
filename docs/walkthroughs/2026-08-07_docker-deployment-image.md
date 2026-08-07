# Docker deployment image

**Date:** 2026-08-07

## Summary

Added a production-ready `Dockerfile` so the application can be built into an OCI image and pulled/run on the VPS, plus the supporting `.dockerignore` and a missing `.env.example` (referenced by `.gitignore` but never checked in). No application code changed.

## Files changed

**Repo root**
- `Dockerfile` (new) — two-stage build: `eclipse-temurin:26-jdk-alpine` builds the jar via `./mvnw clean package -DskipTests` (with a separate `dependency:go-offline` layer for cache reuse), `eclipse-temurin:26-jre-alpine` runs it as a non-root `spring` user. Defaults `SPRING_PROFILES_ACTIVE=prod`, exposes `8022`.
- `.dockerignore` (new) — excludes `target/`, `logs/`, `.git/`, `.idea/`, docs, and env files from the build context.
- `.env.example` (new) — documents `DATABASE`, `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `SPRING_PROFILES_ACTIVE`. Required by `CLAUDE.md` §4 but was missing until now.

**Docs**
- `docs/01-project-overview.md` — new "Deployment / Docker" section.
- `docs/README.md` — new "Deployment" section pointing at the Dockerfile.

## API changes

None.

## Schema changes

None.

## Security impact

- No secret is baked into the image — all DB credentials are supplied at `docker run` time via environment variables / `--env-file`, per `CLAUDE.md` §4 and §11.
- Runtime stage runs as an unprivileged `spring` user, not root.
- TLS is not handled by the image itself — per `CLAUDE.md` §11, terminate TLS at the VPS's reverse proxy/load balancer in front of the container; the container listens on plain HTTP on `8022`.

## Configuration

- No new Spring config keys. `.env.example` documents the existing `DATABASE*` variables already consumed by `application-prod.properties`.

## Known limitations / follow-up

- Verified locally: `docker build` succeeds, and `docker run` boots the JVM and Spring context correctly, failing only on the expected `Connection refused` to Postgres (none was running in the smoke test). Found and fixed one real bug in the process: `logback-spring.xml`'s rolling file appender writes to the relative path `logs/health-care.log`, but the non-root `spring` runtime user couldn't create that directory under root-owned `/app` — the Dockerfile now `mkdir`s `logs/` and `chown`s it to `spring` before switching users.
- An actual `docker run` against a live Postgres on the VPS should still be smoke-tested after first deploy.
- `JWT_SECRET`/auth-related env vars are intentionally not in `.env.example` yet — no `auth` feature package exists in the codebase yet (per `docs/01-project-overview.md`). Add them when auth is implemented.
