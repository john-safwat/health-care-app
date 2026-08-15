# Project Overview

Elevate Health Care backend — Spring Boot 4.1.0, Java 17 LTS, Maven. Group `com.elevate`, artifact `health_care`.

## Architecture baseline

Feature-sliced packages under `com.elevate.health_care`:

```
common/                 cross-cutting code shared by every feature
├── audit/              Spring Data JPA auditing — AuditorAwareImpl (createdBy/updatedBy)
├── base/               abstract @MappedSuperclass — BaseEntity (createdAt/updatedAt/createdBy/updatedBy)
├── exception/          custom domain exceptions — InvalidCredentialsException, EmailAlreadyRegisteredException, PhoneAlreadyRegisteredException, EntityNotFoundException
├── exception_handler/  global @RestControllerAdvice — HealthCareExceptionHandler
├── respose/            response envelope — BaseResponseBody (sealed Success/Fail records + static factories + builders) + FieldError
├── i18n/               locale + message-key constants — SupportedLocales, MessageKeys
├── validation/         shared Bean-Validation constraints — SecurePassword (+ SecurePasswordValidator)
└── config/             @Configuration classes — LocalizationConfig (LocaleResolver), SecurityConfig (SecurityFilterChain/PasswordEncoder/AuthenticationManager), ValidationConfig (MessageSource-wired validator), PasswordPolicyProperties
```

`common/util/` previously held `TranslationResolver`, a small helper for the documented-but-not-implemented domain-data translation pattern. The pattern is still documented in [05-localization.md](05-localization.md), but the helper has been retired — no feature has yet owned translatable domain data, and the locale-suffixed-column translation logic is small enough to re-derive in a mapper when the first feature needs it. Re-introduce it only if a second feature needs the same lookup.

Note: the `common/respose/` package directory is misspelled (should be `common/response/`). The typo is preserved in this conversion — renaming it touches every call site in the codebase and is tracked as a follow-up, not bundled here.

`common/security/` holds the JWT authentication plumbing (`JWTService`, `JWTAuthFilter`, `AppAuthenticationProvider`, `SecurityConstants`); `common/config/SecurityConfig.java` wires it into the `SecurityFilterChain` and, as of this pass, also carries `@EnableMethodSecurity` so `@PreAuthorize` on controllers/services is enforced. See [04-security.md](04-security.md) for the full picture.

The first feature package, `features/auth/` (`AppUser` + `RefreshToken` entities, `UserRoles` enum, `AuthRepository` + `RefreshTokenRepository`, the `AuthService` interface / `AuthServiceImpl` login/register/refresh/logout service, `controller/AuthController.java`, and `dto/` request/response records), is consumed by `common/security/` for authentication. `AuthService` was converted from a concrete class to an interface + `AuthServiceImpl` so callers depend on the abstraction, not the implementation (CLAUDE.md §6, Dependency Inversion) — every service added since follows the same interface + `*Impl` shape from the start. `AuthController` now exposes `login`/`refresh`/`logout`/`register/*` (`/v1/auth/...`, public except the two admin-provisioning register endpoints) — full reference in [03-api-reference.md](03-api-reference.md), token/rotation design in [04-security.md](04-security.md).

`features/patient/`, `features/doctor/`, and `features/admin/` each now have a full Controller → Service (interface) → ServiceImpl → Mapper → Repository stack for **self-service profile management**, organized into `controller/`, `service/`, `mapper/`, `dto/`, `entity/`, `repository/` subfolders (matching `features/auth/`'s existing `service/` layout): `PatientProfileController`/`DoctorProfileController`/`AdminProfileController` expose `GET`/`PATCH /api/v1/{resource}/me` (plus dependent/credential sub-resource CRUD for patient/doctor respectively), each `@PreAuthorize`-gated to its own role. Each feature's mapper is a MapStruct `@Mapper(componentModel = "spring")` interface, not a hand-written class (see Dependencies added, below). Full endpoint reference: [03-api-reference.md](03-api-reference.md); security rationale: [04-security.md](04-security.md). The underlying entities (`PatientProfile` + `InsurancePlan`/`Dependent`/`DependentRelationship`, `DoctorProfile` + `Credential`, `ClinicAdminProfile`/`AdminProfile`) are each a `@MapsId` one-to-one with `AppUser`, persisted by `AuthServiceImpl.register*`; `ClinicAdminProfile` has no controller yet. `appointment`, `medical_record`, … remain unbuilt.

## Cross-cutting infrastructure

### Correlation IDs (not currently implemented)

A correlation-id filter (`common/config/CorrelationIdFilter.java`) previously read/generated an `X-Correlation-Id` per request and placed it in SLF4J's MDC under `correlationId`. It was removed when the AOP update-audit aspect was replaced with Spring Data JPA auditing (commit `7f9cbe3`), so the `correlationId` placeholder in the `logback-spring.xml` pattern is currently always the default (`-`) and a request can't yet be traced across layers by ID. Re-add a filter/populator when request tracing is needed again.

### Auditing (createdBy / updatedBy)

`@EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")` on `HealthCareApplication` together with `common/audit/AuditorAwareImpl.java` provide Spring Data JPA auditing. Entities carrying `@CreatedDate` / `@LastModifiedDate` (and, once auth exists, `@CreatedBy` / `@LastModifiedBy`) get `createdAt` / `updatedAt` / `createdBy` / `updatedBy` populated automatically. The four columns themselves are defined once on `common/base/BaseEntity.java`, a `@MappedSuperclass` registered with `AuditingEntityListener` and using Lombok (`@Getter @Setter @NoArgsConstructor(PROTECTED)`) per the standard entity shape in `CLAUDE.md` §5.2; every future `@Entity` should `extends BaseEntity` rather than redeclaring the columns. No entity uses it yet (pre-feature scaffold).

`AuditorAwareImpl` currently returns the fixed string `"System User"` — until authentication exists it can't know the real actor. Once `auth` lands, change it to read the principal from `SecurityContextHolder` (see [04-security.md](04-security.md) known gaps), completing the `createdBy`/`updatedBy`-style audit trail referenced in `CLAUDE.md` §11. This replaced the earlier AOP `UpdateAuditAspect` write-logging aspect (commit `7f9cbe3`).

### Localization (i18n)

`common/config/LocalizationConfig.java`'s `LocaleResolver` bean (`AcceptHeaderLocaleResolver`, restricted to `SupportedLocales.ALL`) resolves the response locale from the `Accept-Language` header — English (default) and Arabic today. `spring.messages.basename=i18n/messages` (`application.properties`) points Boot's auto-configured `MessageSource` at `src/main/resources/i18n/messages.properties` / `messages_ar.properties`, which `common/exception_handler/HealthCareExceptionHandler.java` resolves through automatically, and `common/config/ValidationConfig.java` wires that same `MessageSource` into a `LocalValidatorFactoryBean` (the MVC validator) via `setValidationMessageSource(...)` so `message="{key}"` Bean-Validation templates on request-DTO fields localize per `Accept-Language` (the request DTOs in `features/auth/dto/` and the `@SecurePassword` constraint in `common/validation/` all use this). See [05-localization.md](05-localization.md) for the full mechanism, the message-key convention, and the documented (not yet implemented) pattern for translating future domain data.

### Logging configuration

`src/main/resources/logback-spring.xml` defines a single readable pattern (`timestamp level [correlationId] logger : message`) used by both:

- a console appender (for local dev / `stdout` in any environment), and
- a rolling file appender writing to `logs/health-care.log` (20MB per file, daily rollover, 30-day/1GB retention) so update history is actually persisted and reviewable, not just visible while the process is running.

`logs/` is gitignored — it's runtime output, not source.

`logging.level.*` properties in `application-<profile>.properties` continue to override levels on top of this base config as usual.

## Dependencies added

- `org.projectlombok:lombok` — annotation processor wired into `maven-compiler-plugin` per the standard shape in `CLAUDE.md` §5.2 (entities: `@Getter + @Setter + @NoArgsConstructor(PROTECTED)`) and §6 / §18 (services / handlers: `@RequiredArgsConstructor`, `@Slf4j`).
- `org.mapstruct:mapstruct` (+ `mapstruct-processor` annotation processor, + `org.projectlombok:lombok-mapstruct-binding` so Lombok's generated getters/setters are visible to MapStruct's processor) — adopted project-wide per `CLAUDE.md` §6 ("if MapStruct is introduced, do it project-wide, not for one feature only"): all three `Entity <-> DTO` mappers (`PatientProfileMapper`, `DoctorProfileMapper`, `AdminProfileMapper`) are `@Mapper(componentModel = "spring")` interfaces with a generated `*Impl` (`target/generated-sources/annotations`), not hand-written `@Component` classes. The `annotationProcessorPaths` order in `maven-compiler-plugin` matters: `lombok`, then `lombok-mapstruct-binding`, then `mapstruct-processor`.
- `spring-boot-starter-aspectj` — remains in the pom from the earlier AOP `UpdateAuditAspect`; that aspect was removed (commit `7f9cbe3`), so the dependency is currently unused and a candidate for removal.

## Configuration profiles

`application.properties` defaults `spring.profiles.active=dev`; production activates `prod` via the `SPRING_PROFILES_ACTIVE` env var (see the Dockerfile and `.env.example`) — never activate more than one profile at a time (`CLAUDE.md` §4). `logback-spring.xml` applies uniformly across profiles; `logging.level.*` overrides in `application-<profile>.properties` still take effect.

Both `dev` and `prod` set `spring.docker.compose.enabled=false`. Without this, Spring Boot's Docker Compose support auto-starts the local Postgres container in `compose.yaml` and creates connection-details beans from it that take priority over `spring.datasource.url=${DATABASE_URL}`, silently redirecting the app to the local container regardless of what `DATABASE_URL` is set to. With it disabled, the app always connects to the database at `DATABASE_URL` (see `.env`) — the shared server by default, not a local machine.

## Caching (Redis)

Distributed caching is enabled via `spring-boot-starter-data-redis` and `spring-boot-starter-cache` (`com.elevate.health_care.common.config.CacheConfig`).
- **Fail-Open Resilience**: Configured with a custom `CacheErrorHandler` that catches Redis connection and serialization exceptions, logging a warning and falling back directly to primary database queries.
- **Cache Regions & TTL**:
  - `specialties`: 60m TTL (specialty catalog listings).
  - `user-directory`: 30m TTL (user metadata lookups across services).
  - `doctor-profile`: 15m TTL (doctor public profile views).
  - `clinic-profile`: 15m TTL (clinic public profile views).
  - `rating-summary`: 15m TTL (doctor and clinic aggregate reviews).
- **Evictions**: All mutation paths (`update`, `delete`, `approve`, `review-create`) are paired with explicit `@CacheEvict` annotations.
- **Local / Test Environments**: `compose.yaml` provides a local `redis:7-alpine` container service. Integration tests configure `spring.cache.type=simple` for fast in-memory execution.

## Multi-Channel Messaging & Asynchronous Event Processing

`features/notification/messaging/` implements an extensible multi-channel messaging system following the Strategy pattern:
- **`MessageChannel` & `MessageSender` SPI**:
  - `IN_APP` (`InAppMessageSender`): Persists notification entities to `NotificationRepository`.
  - `EMAIL` (`EmailMessageSender`): Dispatches SMTP emails using `JavaMailSender` (`spring-boot-starter-mail`), with recipient addresses resolved via `UserDirectoryService`.
  - `PUSH` (`PushMessageSender`) & `SMS` (`SmsMessageSender`): Modular extension stubs toggled via `app.messaging.push.enabled` and `app.messaging.sms.enabled`.
- **`MessageDispatcher`**: Handles multi-channel routing fan-out based on typed `MessagingProperties` configurations (e.g. appointment events route to both `IN_APP` and `EMAIL`), with channel-isolated exception handling.
- **Asynchronous Execution & Transaction Isolation**: `ReservationNotificationListener` listens to domain events with `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` and executes on a dedicated `notificationExecutor` (`@Async`).

## Deployment / Docker

The repo-root `Dockerfile` is a two-stage build:

1. **Build stage** — `eclipse-temurin:17-jdk-alpine`, runs `./mvnw clean package -DskipTests` to produce `target/health_care-*.jar`. Dependencies are resolved in a separate `dependency:go-offline` layer (before `src/` is copied in) so an unchanged `pom.xml` reuses Docker's layer cache across source-only rebuilds.
2. **Runtime stage** — `eclipse-temurin:17-jre-alpine`, copies only the built jar, runs as a non-root `spring` user, and defaults `SPRING_PROFILES_ACTIVE=prod`. Exposes `8022` (matches `server.port` in `application.properties`).

No secret is baked into the image. `DATABASE`, `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `REDIS_HOST`, `SMTP_HOST`, etc. must be supplied as container environment variables at `docker run` time — see `.env.example` for the full list.

`.dockerignore` excludes `target/`, `logs/`, `.git/`, `.idea/`, docs, and env files from the build context.

### Deploy script

`scripts/deploy.sh` automates the full release: build the image locally, push it to Docker Hub (`johnsafwat/health-care:latest`), then SSH to the VPS to pull the new image and restart the `health-care` container. Run it from the repo root:

```bash
export DOCKERHUB_USERNAME=johnsafwat
export DOCKERHUB_TOKEN=<docker-hub-access-token>
./scripts/deploy.sh
```

`DOCKERHUB_USERNAME` and `DOCKERHUB_TOKEN` are required (the script fails fast if either is missing) and are never written to disk or logged — the token is piped into `docker login --password-stdin`. `IMAGE`, `SSH_TARGET`, `REMOTE_ENV_PATH`, `CONTAINER_NAME` (default `health_care_app`, matching the container name already in use on the VPS), `PORT`, and `PLATFORM` are all overridable env vars with defaults matching the current VPS setup (see the script header for the full list). The build always targets `linux/amd64` (`PLATFORM` default) regardless of the host machine's architecture, since Docker Desktop on Apple Silicon otherwise produces an arm64 image the VPS can't run.

On the server, the script pulls the new image, stops/removes the existing `health-care` container if present, starts a new one with `--restart unless-stopped --env-file /root/health-care/.env -p 8022:8022`, prunes dangling images, and exits non-zero if the container isn't running afterward. The remote `.env` file itself is managed manually on the VPS — the script never creates, edits, or transfers it.

The `johnsafwat/health-care` Docker Hub repository is public, so the VPS needs no Docker Hub credentials to pull — only the machine running `deploy.sh` needs `DOCKERHUB_USERNAME`/`DOCKERHUB_TOKEN` to push.
