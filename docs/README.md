# Elevate Health Care — Documentation Index

## Architecture

- [01-project-overview.md](01-project-overview.md) — architecture baseline, package layout, cross-cutting infrastructure.

## Data

- [02-database-schema.md](02-database-schema.md) — tables, columns, and the `@MapsId` shared-PK pattern for role profiles (no Flyway yet — schema via `ddl-auto`).

## API

- [03-api-reference.md](03-api-reference.md) — endpoint reference: patient/doctor/admin self-service profile controllers.

## Localization

- [05-localization.md](05-localization.md) — supported locales, `Accept-Language` resolution, system/validation message localization, domain-data translation pattern.

## Security

- [04-security.md](04-security.md) — auth, authorization, PHI handling, logging/audit policy.

## Deployment

- `Dockerfile` (repo root) — multi-stage build producing the deployable runtime image; see [01-project-overview.md](01-project-overview.md#deployment--docker) for details.

## Walkthroughs

- [walkthroughs/README.md](walkthroughs/README.md) — chronological index of feature/fix walkthroughs.
