# Project Overview

Elevate Health Care backend — Spring Boot 4.1.0, Java 26, Maven. Group `com.elevate`, artifact `health_care`.

## Architecture baseline

Feature-sliced packages under `com.elevate.health_care`:

```
common/                 cross-cutting code shared by every feature
├── audit/              Spring Data JPA auditing — AuditorAwareImpl (createdBy/updatedBy)
├── base/               abstract @MappedSuperclass — BaseEntity (createdAt/updatedAt/createdBy/updatedBy)
├── exception_handler/  global @RestControllerAdvice — HealthCareExceptionHandler
├── respose/            response envelope — BaseResponseBody (sealed Success/Fail records + static factories + builders)
├── i18n/               locale + message-key constants — SupportedLocales, MessageKeys
├── config/             @Configuration classes — LocalizationConfig (LocaleResolver bean), SecurityConfig, JpaAuditingConfig
└── exception/          custom domain exceptions — DuplicateResourceException (409)
```

`common/util/` previously held `TranslationResolver`, a small helper for the documented-but-not-implemented domain-data translation pattern. The pattern is still documented in [05-localization.md](05-localization.md), but the helper has been retired — no feature has yet owned translatable domain data, and the locale-suffixed-column translation logic is small enough to re-derive in a mapper when the first feature needs it. Re-introduce it only if a second feature needs the same lookup.

Note: the `common/respose/` package directory is misspelled (should be `common/response/`). The typo is preserved in this conversion — renaming it touches every call site in the codebase and is tracked as a follow-up, not bundled here.

`common/security/` holds the JWT authentication plumbing (`JWTService`, `JWTAuthFilter`, `AppAuthenticationProvider`, `SecurityConstants`) and the filter-level error writers (`RestAuthenticationEntryPoint` → 401, `RestAccessDeniedHandler` → 403); `common/config/SecurityConfig.java` wires it all into the `SecurityFilterChain`. See [04-security.md](04-security.md) for the full picture.

The first feature package, `auth/`, has landed and now exposes register/login/refresh endpoints — see [03-api-reference.md](03-api-reference.md). It follows the vertical-slice shape: `controller/` (`AuthController`), `service/` (`AuthService` interface + `AuthServiceImpl`), `repository/` (`AuthRepository`), `entity/` (`AppUser`), `enums/` (`UserRoles`), `dto/` records, and `mapper/` (`AuthMapper`). The `patient/` feature has also landed — the authenticated user's own profile (`controller/` `PatientController`, `service/` `PatientService` interface + `PatientServiceImpl`, `repository/` `PatientRepository`, `entity/` `Patient`, `enums/` `Gender`, `dto/` records, `mapper/` `PatientMapper`, plus `crypto/` `AesGcmTextEncryptor` + `MedicalHistoryAttributeConverter` for field-level medical-history encryption) — see [03-api-reference.md](03-api-reference.md) and [04-security.md](04-security.md). The `doctor/` feature has landed too — doctor profiles, weekly availability and the public search/browse directory (`controller/` `DoctorController`, `service/` `DoctorService` interface + `DoctorServiceImpl`, `repository/` `DoctorRepository` + `DoctorSpecifications`, `entity/` `Doctor` + `DoctorAvailability`, `dto/` records, `mapper/` `DoctorMapper`) — and `specialty/` is now its own top-level feature package (`controller/` `SpecialtyController`, `service/` `SpecialtyService` + `SpecialtyServiceImpl`, `repository/` `SpecialtyRepository`, `entity/` `Specialty`, `mapper/` `SpecialtyMapper`, `dto/` records), extracted from `doctor/` so it sits at the same level as the other features per `CLAUDE.md` §1. `appointment`, `medical_record`, … remain unbuilt. (Moved out of the earlier `features/auth/` layout in the 2026-08-11 refactor — see [walkthroughs/2026-08-11_auth-feature-refactor.md](walkthroughs/2026-08-11_auth-feature-refactor.md); the current sub-package hierarchy landed on the `auth` branch — see [walkthroughs/2026-08-11_auth-package-hierarchy.md](walkthroughs/2026-08-11_auth-package-hierarchy.md).)

## Cross-cutting infrastructure

### Correlation IDs (not currently implemented)

A correlation-id filter (`common/config/CorrelationIdFilter.java`) previously read/generated an `X-Correlation-Id` per request and placed it in SLF4J's MDC under `correlationId`. It was removed when the AOP update-audit aspect was replaced with Spring Data JPA auditing (commit `7f9cbe3`), so the `correlationId` placeholder in the `logback-spring.xml` pattern is currently always the default (`-`) and a request can't yet be traced across layers by ID. Re-add a filter/populator when request tracing is needed again.

### Auditing (createdBy / updatedBy)

`common/config/JpaAuditingConfig.java` carries `@EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")` (extracted from `HealthCareApplication`, per `CLAUDE.md` §14) together with `common/audit/AuditorAwareImpl.java` provide Spring Data JPA auditing. Entities carrying `@CreatedDate` / `@LastModifiedDate` (and `@CreatedBy` / `@LastModifiedBy`) get `createdAt` / `updatedAt` / `createdBy` / `updatedBy` populated automatically. The four columns themselves are defined once on `common/base/BaseEntity.java`, a `@MappedSuperclass` registered with `AuditingEntityListener` and using Lombok (`@Getter @Setter @NoArgsConstructor(PROTECTED)`) per the standard entity shape in `CLAUDE.md` §5.2; every future `@Entity` should `extends BaseEntity` rather than redeclaring the columns. Used today by `AppUser` and `Patient`.

`AuditorAwareImpl` reads the authenticated principal from `SecurityContextHolder` (through Spring Security's `UserDetails` contract, so `common/` stays free of feature imports) and records the actor's login identifier as `createdBy`/`updatedBy`; unauthenticated writes such as self-signup fall back to `"System User"` (see [04-security.md](04-security.md)). This replaced the earlier AOP `UpdateAuditAspect` write-logging aspect (commit `7f9cbe3`).

### Localization (i18n)

`common/config/LocalizationConfig.java`'s `LocaleResolver` bean (`AcceptHeaderLocaleResolver`, restricted to `SupportedLocales.ALL`) resolves the response locale from the `Accept-Language` header — **Arabic (default) and English** today (`SupportedLocales.DEFAULT = ARABIC`; a request without the header, or with an unsupported language tag, is answered in Arabic). `spring.messages.basename=i18n/messages` (`application.properties`) points Boot's auto-configured `MessageSource` at `src/main/resources/i18n/messages.properties` / `messages_ar.properties`, which `common/exception_handler/HealthCareExceptionHandler.java` and, once `spring-boot-starter-validation`'s Bean Validation constraints are in use, `@NotBlank`/etc. both resolve through automatically. See [05-localization.md](05-localization.md) for the full mechanism, the message-key convention, and the documented (not yet implemented) pattern for translating future domain data.

### Logging configuration

`src/main/resources/logback-spring.xml` defines a single readable pattern (`timestamp level [correlationId] logger : message`) used by both:

- a console appender (for local dev / `stdout` in any environment), and
- a rolling file appender writing to `logs/health-care.log` (20MB per file, daily rollover, 30-day/1GB retention) so update history is actually persisted and reviewable, not just visible while the process is running.

`logs/` is gitignored — it's runtime output, not source.

`logging.level.*` properties in `application-<profile>.properties` continue to override levels on top of this base config as usual.

## Dependencies added

- `org.projectlombok:lombok` — annotation processor wired into `maven-compiler-plugin` per the standard shape in `CLAUDE.md` §5.2 (entities: `@Getter + @Setter + @NoArgsConstructor(PROTECTED)`) and §6 / §18 (services / handlers: `@RequiredArgsConstructor`, `@Slf4j`).
- `spring-boot-starter-flyway` (+ `org.flywaydb:flyway-database-postgresql`) — schema is Flyway-managed (`CLAUDE.md` §5.1); migrations live in `src/main/resources/db/migration/` and the current shape is documented in [02-database-schema.md](02-database-schema.md). The Boot 4.1 `spring-boot-starter-flyway` artifact is required (not bare `flyway-core`), because Boot 4 ships its auto-configurations in per-starter modules.
- `spring-boot-starter-aspectj` — remains in the pom from the earlier AOP `UpdateAuditAspect`; that aspect was removed (commit `7f9cbe3`), so the dependency is currently unused and a candidate for removal.
- `org.mapstruct:mapstruct` (+ `mapstruct-processor`) — project-wide bean-mapping for `Entity ↔ DTO` (`CLAUDE.md` §6); every feature mapper is a `@Mapper(componentModel = "spring")` interface whose generated `*MapperImpl` is a Spring bean, replacing the hand-written `@Component` mappers (see [walkthroughs/2026-08-12_mapstruct-mappers.md](walkthroughs/2026-08-12_mapstruct-mappers.md)).

## Configuration profiles

`application.properties` defaults `spring.profiles.active=dev`; production activates `prod` via the `SPRING_PROFILES_ACTIVE` env var (see the Dockerfile and `.env.example`) — never activate more than one profile at a time (`CLAUDE.md` §4). For local development, a **gitignored** `application-local.properties` supplies the datasource + JWT + encryption-key values that would otherwise come from `DATABASE_URL` / `DATABASE_USERNAME` / `DATABASE_PASSWORD` / `JWT_SECRET` / `MEDICAL_HISTORY_ENCRYPTION_KEY` / expiry env vars; it is activated with `SPRING_PROFILES_ACTIVE=dev,local` (this machine has it set persistently via `setx`), so `.\mvnw.cmd spring-boot:run` needs no exported variables. Schema is Flyway-managed in every profile: `spring.jpa.hibernate.ddl-auto` is `validate` in both `dev` and `prod` (`CLAUDE.md` §5.1), so Hibernate verifies but never mutates the schema. `logback-spring.xml` applies uniformly across profiles; `logging.level.*` overrides in `application-<profile>.properties` still take effect.

## Deployment / Docker

The repo-root `Dockerfile` is a two-stage build:

1. **Build stage** — `eclipse-temurin:26-jdk-alpine`, runs `./mvnw clean package -DskipTests` to produce `target/health_care-*.jar`. Dependencies are resolved in a separate `dependency:go-offline` layer (before `src/` is copied in) so an unchanged `pom.xml` reuses Docker's layer cache across source-only rebuilds.
2. **Runtime stage** — `eclipse-temurin:26-jre-alpine`, copies only the built jar, runs as a non-root `spring` user, and defaults `SPRING_PROFILES_ACTIVE=prod`. Exposes `8022` (matches `server.port` in `application.properties`).

No secret is baked into the image. `DATABASE`, `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` (consumed by `application-prod.properties`) must be supplied as container environment variables at `docker run` time — see `.env.example` for the full list. Build and run on the VPS with:

```bash
docker build -t health-care:latest .
docker run -d --name health-care -p 8022:8022 --env-file .env health-care:latest
```

`.dockerignore` excludes `target/`, `logs/`, `.git/`, `.idea/`, docs, and env files from the build context.
