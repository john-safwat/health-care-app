# Elevate Health Care — Spring Boot Backend — Claude Development Rules

> **Claude must read and follow every rule in this file before starting _any_ task.**
> These rules are non-negotiable and apply to **every kind of work** — a new feature, a bug fix, a refactor, a chore, a one-line hot-fix, a spike, or a question whose answer leads to a code change. "It's only a small change" is never grounds to skip a rule.
>
> A task does not end with the code compiling or the endpoint responding `200`. **A task ends only when the relevant `docs/*.md` files have been updated** to reflect the change (see §22 — Post-Task Documentation Updates). Any PR that changes behaviour without touching the matching docs is incomplete.
>
> Scope: the Spring Boot backend at the repository root (group `com.elevate`, artifact `health_care`, Java 17 LTS, Maven, Spring Boot 4.1.0). This service handles **healthcare data** — patients, providers, appointments, and clinical records are treated as sensitive by default (see §11 — Security & PHI Handling) even before a formal compliance programme is defined.

---

## 0. Pre-Task Checklist

Before writing a single line of code, Claude must:

1. Read this file in full.
2. **Create a written plan** for the task — listing every class that will be created or modified, the package it lives in, the approach, and any decisions made — and **wait for explicit approval** before proceeding. No code is written until the plan is approved.
3. **Check `docs/03-api-reference.md`** (once it exists — create it on first endpoint work) to confirm the endpoint being changed doesn't already exist under a different name or path. Never define two endpoints that do the same thing.
4. **Check the domain package** for the feature (`src/main/java/com/elevate/health_care/<feature>/`) before adding a new entity, DTO, service, or repository. Extend or reuse what's there rather than duplicating it.
5. Grep the codebase for existing entities, repositories, mappers, and utility classes that already cover the requirement. If something exists, extend or parameterise it rather than reinventing it; justify any new implementation in the walkthrough.
6. State the plan and wait for approval on any destructive or irreversible action (dropping/altering a production table, editing a committed Flyway migration, force-push, deleting generated files, running `mvn clean` against a build someone else depends on, etc.).

---

## 1. Project Structure & Package Organization

The codebase is organised **by feature (vertical slice)**, not by technical layer. Every clinical/business concern lives under `com.elevate.health_care.features.<feature>`, each split internally into per-layer subpackages; `common/` holds cross-cutting code, and the base package itself carries only the application entry point:

```
src/main/java/com/elevate/health_care/
├── HealthCareApplication.java        # @SpringBootApplication entry point — no business logic here
├── HomeController.java               # root landing/health endpoint only — not a feature, stays out of features/
├── common/                           # Cross-cutting code shared by every feature
│   ├── audit/                        # AuditorAwareImpl — resolves createdBy/updatedBy
│   ├── base/                         # BaseEntity — shared id/createdAt/updatedAt superclass
│   ├── config/                       # @Configuration classes (SecurityConfig, LocalizationConfig, ValidationConfig, PasswordPolicyProperties...)
│   ├── exception/                    # Custom exception classes (EntityNotFoundException, EmailAlreadyRegisteredException, PhoneAlreadyRegisteredException, InvalidCredentialsException...)
│   ├── exception_handler/            # The global @RestControllerAdvice (HealthCareExceptionHandler)
│   ├── i18n/                         # MessageKeys, SupportedLocales
│   ├── respose/                      # Shared response envelope (BaseResponseBody, FieldError) — misspelled package name, see note below
│   ├── security/                     # JWTService, JWTAuthFilter, AppAuthenticationProvider, SecurityConstants
│   └── validation/                   # Custom Bean Validation constraints (SecurePassword...)
└── features/
    ├── auth/
    │   ├── controller/                # AuthController
    │   ├── dto/                       # LoginRequest, RegisterXRequest, AuthResponse...
    │   ├── enitity/                   # AppUser, RefreshToken, UserRoles — misspelled package name, see note below
    │   ├── repository/                # AuthRepository, RefreshTokenRepository
    │   └── service/                   # AuthService (interface) + AuthServiceImpl
    ├── patient/
    │   ├── controller/                # PatientProfileController
    │   ├── dto/                       # inbound/outbound DTOs (records)
    │   ├── entity/                    # PatientProfile, Dependent, DependentRelationship, InsurancePlan
    │   ├── mapper/                    # PatientProfileMapper
    │   ├── repository/
    │   └── service/                   # interface + Impl
    ├── doctor/
    │   └── ... (same shape as patient: controller/, dto/, entity/, mapper/, repository/, service/)
    └── admin/
        └── ... (same shape as patient: controller/, dto/, entity/, mapper/, repository/, service/)
```

> **Existing misspelled packages — do not silently "fix":** `features/auth/enitity/` and `common/respose/` are typos, but they are already load-bearing: every class in `auth` and every response-envelope import across the codebase depends on the current spelling. Renaming either is a repo-wide, multi-file refactor and must go through §0's plan-and-approval step like any other refactor, not be done as a drive-by fix. New code must match the **existing** spelling rather than introducing a second, correctly-spelled package that fragments the codebase further.

Rules:

- Every feature package lives under `com.elevate.health_care.features.<feature>` (`auth`, `patient`, `doctor`, `admin`, …) — do **not** add a new feature directly under the base package.
- Within a feature package, split by technical layer into subpackages: `controller/`, `dto/`, `entity/`, `mapper/`, `repository/`, `service/`. Only create the subpackages a feature actually needs — e.g., `auth` has no `mapper/` because its service maps DTOs inline; don't add an empty package purely for symmetry with other features.
- This per-feature layering is **not** a root-level god-package: do **not** create `com.elevate.health_care.controller`, `.service`, `.repository`, or `.entity` packages that span every feature — each feature's own `controller/`, `service/`, etc. holds only that feature's classes.
- A feature package may depend on `common/` freely. A feature package may depend on another feature package **only** through its public interface (service interface + DTOs) — never reach into another feature's `repository/` or `entity/` package directly.
- `common/` may never import from a feature package. If two features need to share domain logic, either it belongs in `common/` or one feature genuinely owns it and the other consumes it through a service interface.
- Package-private visibility is the default for anything not meant to be called from another package (e.g., a mapper used only inside its own service). Only widen visibility when a real cross-package caller exists.

---

## 2. Git Commits

- Create a commit after every completed, working unit of change.
- Commit message format:

  ```
  <type>(<scope>): <short description>

  <body — what changed and why, if non-obvious>

  Co-Authored-By: Claude <noreply@anthropic.com>
  ```

- Valid types: `feat`, `fix`, `refactor`, `docs`, `chore`, `build`, `perf`, `security`.
- Scope is the feature package or infrastructure area: `patient`, `appointment`, `doctor`, `auth`, `medical-record`, `security`, `db`, `config`, `ci`.
- Never commit:
  - `application-local.yml`, `.env`, or any file containing real credentials, connection strings, or API keys.
  - `target/`, `.mvn/wrapper/maven-wrapper.jar` (already gitignored — verify before a broad `git add`).
  - Failing builds (`mvn verify` must pass before committing).
  - Commented-out code blocks — delete instead.
  - A modified, already-applied Flyway/Liquibase migration file (see §5 — never edit a migration once it has shipped).
- Never run `--no-verify`, `git push --force` on `main` / `develop` / `release/*`, or `git reset --hard` without explicit user instruction.

---

## 3. Walkthrough History

- After every completed feature, bug fix, or significant refactor, create or update a walkthrough document.
- Location: `docs/walkthroughs/YYYY-MM-DD_<short-slug>.md`
- Each walkthrough file must contain:
  - **Date** of the change.
  - **Summary** — one paragraph describing what was built or changed and why.
  - **Files changed** — every class created or modified, grouped by package.
  - **API changes** — endpoints added, removed, or altered (method, path, request/response shape), and whether `docs/03-api-reference.md` was updated.
  - **Schema changes** — new Flyway migration file(s), what they do, and whether they are backward-compatible with the previous application version (see §5.3 — Zero-downtime migrations).
  - **Security impact** — new roles/permissions, new PHI-adjacent fields, changed authorization rules.
  - **Configuration** — new `application.yml` / `application-<profile>.yml` keys, new environment variables.
  - **Known limitations or follow-up tasks** — anything intentionally deferred.
- The walkthrough index at `docs/walkthroughs/README.md` must be updated with a one-line entry linking to the new file.

---

## 4. Secrets & Environment Configuration

- No credential, API key, or connection string is ever hardcoded in `application.properties` / `application.yml` or in Java source. Every one of them is an environment variable, referenced with Spring's placeholder syntax: `${DB_PASSWORD}`.
- Profile layout:
  - `application.properties` (or `application.yml`) — profile-agnostic defaults only (`spring.application.name`, non-sensitive framework toggles).
  - `application-dev.yml` — local development, safe to commit **only if it contains no secrets** (points at the `compose.yaml` Postgres instance with clearly-fake local credentials).
  - `application-staging.yml` / `application-prod.yml` — structure only, every value sourced from `${ENV_VAR}` placeholders. Real values live in the deployment platform's secret store, never in the repo.
  - `application-local.yml` — gitignored, developer-specific overrides. Add it to `.gitignore` the moment it's introduced.
- Activate a profile via `SPRING_PROFILES_ACTIVE`, never by editing the checked-in default profile per environment.
- Provide a `.env.example` (for `compose.yaml` / local docker usage) listing every required variable with no real values: `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `DB_URL`, `JWT_SECRET`, `JWT_EXPIRATION`, plus any third-party integration key introduced later.
- `compose.yaml` is for **local development only**. It must never contain a value that also protects staging/production data.
- If a required secret is missing at boot, the application must fail fast (Spring's `@ConfigurationProperties` with `@Validated` + `@NotBlank` on required fields, or explicit `@PostConstruct` checks) — never silently fall back to an empty string or a hardcoded default for anything security-relevant (JWT signing key, DB password).

---

## 5. Database, Entities & Migrations

### 5.1 Migrations

- Schema changes go through **Flyway** migration files under `src/main/resources/db/migration/`, named `V<version>__<description>.sql` (e.g., `V1__create_patient_table.sql`). If Flyway is not yet on the classpath when this rule is first applied, add `spring-boot-starter-jdbc` (already present) + the `org.flywaydb:flyway-core` (and `flyway-database-postgresql` for Postgres 10+) dependency before writing the first migration — do not rely on `spring.jpa.hibernate.ddl-auto=update` for anything beyond a throwaway local sandbox.
- `spring.jpa.hibernate.ddl-auto` must be `validate` (or `none`) in every profile except a developer's own `application-local.yml`. Hibernate must never be the source of truth for schema shape outside a laptop.
- **Never edit a migration file that has already been applied in any shared environment** (staging, prod, or a teammate's machine). Ship a new migration instead, even to fix a mistake in the previous one.
- One logical schema change per migration file. Do not bundle an unrelated table change into the same file as a feature migration.

### 5.2 Entities

- One `@Entity` per aggregate root table, named after the domain concept (`Patient`, `Appointment`, `Doctor`), placed at the top level of its feature package.
- Use Lombok deliberately, not by default: `@Getter` + `@NoArgsConstructor(access = AccessLevel.PROTECTED)` + a package-visible all-args constructor (or a static factory) is the standard shape for a JPA entity. **Never** put `@Data` on an `@Entity` — it generates `equals`/`hashCode` over all fields (including lazy associations, which triggers N+1 loads and breaks Hibernate proxies) and a mutable `toString()` that can leak PHI into logs.
- Entity identity equality is based on the database `id` only, once assigned:

  ```java
  @Override
  public boolean equals(Object o) {
      if (this == o) return true;
      if (!(o instanceof Patient other)) return false;
      return id != null && id.equals(other.id);
  }

  @Override
  public int hashCode() {
      return getClass().hashCode();
  }
  ```

- Bidirectional associations always designate one side `mappedBy` and provide a helper method (`addAppointment(...)` / `removeAppointment(...)`) that keeps both sides in sync — never set only one side of a bidirectional relationship.
- Default fetch type for `@ManyToOne` / `@OneToOne` is `LAZY` unless there is a measured reason to eagerly fetch. `@OneToMany` / `@ManyToMany` are always `LAZY` (the JPA default).
- Every entity that represents patient/clinical data carries `createdAt`, `updatedAt` (via `@CreatedDate` / `@LastModifiedDate` + `@EntityListeners(AuditingEntityListener.class)`, with `@EnableJpaAuditing` on a `@Configuration` class), and, once auth is wired up, `createdBy` / `updatedBy`.
- The project currently depends on **both** `spring-boot-starter-data-jpa` and `spring-boot-starter-data-jdbc`. Until one is deliberately removed, treat **Spring Data JPA** (`@Entity` + `JpaRepository`) as the primary persistence mechanism for domain aggregates. Do not mix a JDBC `@Table` entity and a JPA `@Entity` for the same table — pick one per aggregate and stay consistent.

### 5.3 Zero-Downtime Migrations

- Never combine a column removal/rename with the release that stops using it. Sequence: (1) add the new column, deploy, backfill, migrate reads/writes to it; (2) a later release drops the old column.
- Adding a `NOT NULL` column to a table that already has rows requires a default or a backfill step in the same or a preceding migration.
- Renaming a column is a drop + add for most tooling — treat it as the two-step process above, not a single `ALTER ... RENAME`, unless the team has confirmed the deploy strategy tolerates a brief schema/code mismatch.

### 5.4 Queries

- Prefer Spring Data derived query methods (`findByEmailAndActiveTrue`) and `@Query` with JPQL for anything more complex. Reserve native SQL (`@Query(nativeQuery = true)`) for cases JPQL genuinely cannot express (window functions, DB-specific features).
- Any query returning a list that could grow unbounded (appointments for a clinic, all patients) must be paginated (`Pageable` / `Page<T>`), never `List<T>` returned wholesale from a repository into a controller.
- N+1 risk: when a listing endpoint needs an association, use `@EntityGraph` or a JPQL `JOIN FETCH`, not a lazy association walked in a loop.

---

## 6. Layered Architecture

Every feature follows the same call chain: **Controller → Service → Repository**. No layer is skipped.

```
PatientController        --calls-->   PatientService (interface)
                                             |
                                       PatientServiceImpl  --calls-->  PatientRepository
                                             |                                |
                                       PatientMapper                    Patient (@Entity)
                                       (Entity <-> DTO)
```

### Rules

- **Controllers** only: bind the HTTP request (`@RequestBody`, `@PathVariable`, `@RequestParam`), validate (`@Valid`), delegate to exactly one service method, and map the service's return value to a `ResponseEntity`. No business logic, no repository calls, no entity manipulation in a controller.
- **Services** hold business logic and own transaction boundaries (`@Transactional`, see §15). A service method receives and returns DTOs or domain types — controllers never see an `@Entity` directly, and services never accept a `PatientController`-shaped request object.
- Define a service **interface** when a feature genuinely has (or is likely to soon have) more than one implementation, or when the interface is consumed by another feature package. For a simple CRUD feature with a single implementation, a concrete `@Service` class is enough — don't add an interface purely for ceremony.
- **Repositories** are `interface XRepository extends JpaRepository<X, Long>` (or `UUID`, per the entity's key type). No business logic lives in a repository beyond derived-query method names and `@Query` definitions.
- **Mappers** convert `Entity ↔ DTO`. Hand-write them as a small `@Component` class (or a set of static methods) unless the team later adopts MapStruct — if MapStruct is introduced, do it project-wide, not for one feature only.
- Constructor injection only. Use Lombok's `@RequiredArgsConstructor` on `final` fields — never field injection (`@Autowired` on a field) and never setter injection.

  ```java
  @Service
  @RequiredArgsConstructor
  public class PatientServiceImpl implements PatientService {
      private final PatientRepository patientRepository;
      private final PatientMapper patientMapper;

      @Override
      @Transactional
      public PatientResponse create(PatientRequest request) {
          Patient patient = patientMapper.toEntity(request);
          return patientMapper.toResponse(patientRepository.save(patient));
      }
  }
  ```

---

## 7. DTOs & Mapping

- Request and response DTOs are **Java `record`s** — immutable, no Lombok needed for them.

  ```java
  public record PatientRequest(
          @NotBlank String firstName,
          @NotBlank String lastName,
          @Past LocalDate dateOfBirth,
          @Email String email
  ) {}

  public record PatientResponse(
          Long id,
          String firstName,
          String lastName,
          LocalDate dateOfBirth,
          String email,
          Instant createdAt
  ) {}
  ```

- A DTO never carries a JPA annotation and an entity never carries a Bean Validation annotation meant for request binding — validation lives on the request DTO, not the entity.
- Never return an `@Entity` (or a JPA-proxied collection) directly from a controller. Serializing an entity leaks lazy-loading exceptions, internal-only fields, and bidirectional-relationship cycles.
- A response DTO only includes fields the consumer needs. Do not default to "map every entity field" — omit internal audit columns, soft-delete flags, and any field the client has no use for.

---

## 8. REST API Conventions

- Base path: `/api/v1/<resource>` — the version prefix is mandatory from the first endpoint (`/api/v1/patients`, `/api/v1/appointments`). A breaking change to a response shape is a new version, not a silent change to `v1`.
- Resource naming: plural nouns, kebab-case for multi-word resources (`/api/v1/medical-records`), no verbs in the path (`POST /api/v1/appointments/{id}/cancel` — a sub-resource action — is acceptable when the state transition isn't a plain field update; prefer `PATCH` for partial updates otherwise).
- HTTP methods map to intent: `GET` (read, no side effects), `POST` (create), `PUT` (full replace), `PATCH` (partial update), `DELETE` (remove or soft-delete per §5.2). `GET`/`DELETE` never take a body.
- Status codes: `200` (read/update/delete success, always wrapped in `BaseResponseBody`), `201` with a `Location` header (create success, wrapped in `BaseResponseBody`), `400` (validation failure), `401` (missing/invalid auth), `403` (authenticated but not authorized), `404` (resource not found), `409` (conflict — duplicate, state mismatch), `422` reserved for semantic validation failures distinct from `400` if the team adopts that distinction, `500` (unhandled — must never leak a stack trace, see §10). **Never return `204 No Content`** — every endpoint must return a structured `BaseResponseBody` JSON envelope (`data: null` with `code: 200` for void operations) so clients always receive a uniform response structure.
- Pagination: `GET` list endpoints accept `page`, `size`, and `sort` query params (Spring's `Pageable` resolves these automatically) and return a `Page<T>`-shaped envelope, never an unbounded array.
- Every controller method is documented with springdoc-openapi annotations (`@Operation`, `@ApiResponse`) once `springdoc-openapi-starter-webmvc-ui` is added to the project — until then, keep `docs/03-api-reference.md` as the source of truth (see §22).
- **When adding a new endpoint**, the same PR must update `docs/03-api-reference.md` with the method, path, request/response shape, and required role.

---

## 9. Validation

- All inbound data is validated with Jakarta Bean Validation on the request DTO (`@NotNull`, `@NotBlank`, `@Email`, `@Past`, `@Size`, `@Pattern`, or a custom constraint annotation for domain rules like a national ID / insurance number format).
- Controller methods that accept a request body declare `@Valid @RequestBody PatientRequest request` — validation is never re-implemented by hand inside the service for something Bean Validation already covers.
- Cross-field or DB-dependent validation (uniqueness of an email, a date range where `endDate` must be after `startDate` in a way that needs a lookup) lives in the **service layer**, not the controller, and raises a typed exception (§10) rather than returning `null`/`false` silently.
- Custom constraint annotations live in `common/validation/` and are reused across features — do not duplicate a regex-based validator per feature.

---

## 10. Error Handling

- All errors returned to a client use Spring's `ProblemDetail` (RFC 7807), produced from a single global handler:

  ```java
  @RestControllerAdvice
  public class GlobalExceptionHandler {

      @ExceptionHandler(EntityNotFoundException.class)
      public ProblemDetail handleNotFound(EntityNotFoundException ex) {
          return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
      }

      @ExceptionHandler(MethodArgumentNotValidException.class)
      public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
          ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
          problem.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                  .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (a, b) -> a)));
          return problem;
      }

      @ExceptionHandler(Exception.class)
      public ProblemDetail handleUnexpected(Exception ex) {
          log.error("Unhandled exception", ex);
          return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
      }
  }
  ```

- Domain-specific exceptions live in `common/exception/` (`EntityNotFoundException`, `DuplicateResourceException`, `InvalidStateTransitionException`, `UnauthorizedActionException`) and extend `RuntimeException`. Services throw these; they never return `null` to signal "not found" and never let a `NullPointerException`, raw `DataIntegrityViolationException`, or JPA exception escape to the client.
- The generic `Exception` handler must never expose the raw exception message or stack trace in the response body — log it server-side (with the correlation/trace ID, see §12) and return a generic message. Stack traces in an HTTP response are a security and PHI leak.
- A repository unique-constraint violation (e.g., duplicate patient email) is caught in the service and re-thrown as a typed `DuplicateResourceException` mapped to `409`, not left to surface as a raw `DataIntegrityViolationException`.

---

## 11. Security & PHI Handling

Even before role/permission requirements are fully specified, treat every patient- and clinician-identifying field as sensitive by default.

- All endpoints are secured by default via a `SecurityFilterChain` bean — an endpoint is public only when explicitly `permitAll()`'d (health checks, `/actuator/health`, login/registration), never by omission.
- Authentication: passwords (once user accounts exist) are hashed with `BCryptPasswordEncoder` (or `Argon2PasswordEncoder`) — never stored or logged in plaintext, never compared with `String.equals`.
- Authorization uses method-level security (`@PreAuthorize("hasRole('DOCTOR')")` / `@PreAuthorize("#patientId == authentication.principal.patientId or hasRole('ADMIN')")`) on service or controller methods for anything beyond a blanket role check — don't scatter `if (user.getRole() == ...)` checks through business logic.
- CORS is configured explicitly (allowed origins, methods, headers) in a `@Configuration` class — never `@CrossOrigin("*")` on a controller that touches patient data.
- CSRF: disabled only for stateless, token-authenticated APIs (JWT/OAuth2 bearer tokens) where session cookies aren't used for auth; re-evaluate if the app ever adds cookie-based session auth.
- **No PHI/PII in logs.** Never log a raw request/response body that contains a patient name, date of birth, diagnosis, address, phone number, or national ID. Log identifiers (`patientId`) instead of the person's name; scrub or omit sensitive fields before logging an object.
- **No PHI/PII in URLs.** Never put a patient's name, SSN/national ID, or similar in a query string — path/query strings end up in access logs, browser history, and proxy logs. Use opaque numeric/UUID identifiers.
- Every write to a patient or clinical record should eventually be attributable to an authenticated actor (`createdBy`/`updatedBy`, §5.2) — this is the foundation of an audit trail, which healthcare compliance regimes (HIPAA-style) require even if formal compliance isn't yet a stated project goal.
- Data in transit: the production profile must enforce TLS (`server.ssl.*` or termination at a load balancer with `server.forward-headers-strategy=framework`); never disable certificate validation to work around a local issue.
- JWT/session secrets follow §4 — sourced from environment variables, never hardcoded, never committed even as a "placeholder" that looks real.

---

## 12. Logging

- Use SLF4J via Lombok's `@Slf4j` on the class, not `System.out.println` or a raw `Logger.getLogger`.
- Log levels: `error` for unhandled/unexpected failures (always with the exception object as the last argument so the stack trace is captured), `warn` for handled-but-notable conditions (a validation rejection, a failed auth attempt), `info` for significant business events (patient created, appointment booked), `debug` for anything useful only while diagnosing a specific issue — never `debug`-level PHI either.
- Structured, parameterized logging only: `log.info("Appointment {} booked for patient {}", appointmentId, patientId)` — never string concatenation (`"Appointment " + id + " booked"`), which defeats log aggregation and risks accidentally concatenating sensitive data into the message template.
- Once request tracing is added (Micrometer Tracing / Sleuth-style), every log line within a request carries the correlation/trace ID so a support investigation can follow one request across layers without correlating by timestamp.

---

## 13. Timestamps & Timezones

- Persist every timestamp as `Instant` (UTC) at the entity level — never `LocalDateTime` for a column that represents an absolute point in time (appointment `createdAt`, `updatedAt`). `LocalDate` / `LocalTime` are fine for genuinely date/time-of-day-only concepts (a patient's date of birth, a clinic's opening hours) that aren't tied to a specific instant.
- The database column type is `timestamptz` (Postgres) so timezone information is never silently dropped.
- Never format a timestamp for display on the backend — return the raw `Instant`/ISO-8601 string in the DTO and let the client (mobile/web) render it in the user's local timezone and locale.
- If the domain ever needs a timezone-aware **appointment slot** (a specific clinic's local time), store both the `Instant` and the IANA timezone id (`ZoneId`) explicitly — don't infer timezone from the server's default.

---

## 14. Configuration & Bean Conventions

- One `@Configuration` class per concern (`SecurityConfig`, `WebConfig`, `JacksonConfig`, `OpenApiConfig`) under `common/config/` — don't accumulate unrelated `@Bean` methods in a single catch-all config class.
- Typed configuration: group related properties behind `@ConfigurationProperties(prefix = "app.jwt")` records/classes rather than injecting individual values with scattered `@Value("${...}")` calls across unrelated classes.
- `@Bean` methods are constructor-injected like everything else — don't reach for static/`ApplicationContext.getBean(...)` lookups.
- Prefer Spring Boot's auto-configuration over hand-rolled setup wherever a starter already covers the need (e.g., don't hand-configure a `DataSource` when `spring-boot-starter-data-jpa` + `application.yml` properties already does it).

---

## 15. Transactions

- `@Transactional` lives on **service** methods, never on controllers or repositories (repository methods inherit Spring Data's own transactional semantics).
- A `@Transactional` method that only reads should be `@Transactional(readOnly = true)` — this both documents intent and lets Hibernate skip dirty-checking overhead.
- Keep transactions short: no outbound HTTP calls, no file I/O, and no long-running computation inside a `@Transactional` method — hold the DB connection only as long as the writes actually need it.
- Never catch and swallow an exception inside a `@Transactional` method in a way that prevents the intended rollback — if a checked exception must trigger a rollback, declare `@Transactional(rollbackFor = Exception.class)` or rethrow as an unchecked exception (the default already rolls back on `RuntimeException`).

---

## 16. Performance & Caching

- Add `@Cacheable` (Spring Cache abstraction) only for genuinely read-heavy, rarely-changing lookups (reference data — specialties, insurance providers, clinic locations), and pair every `@CacheEvict`/`@CachePut` with the mutation that invalidates it. Never cache patient-specific or frequently-mutated data without an explicit invalidation story.
- List endpoints are paginated by default (§8) — an unbounded `findAll()` on a table that can grow (patients, appointments, records) is not acceptable in a controller or service.
- Watch for N+1 queries on any endpoint that returns a list with a nested association; use `@EntityGraph` / `JOIN FETCH` (§5.4) rather than looping and lazy-loading.
- Database indexes for every column used in a `WHERE`, `JOIN`, or `ORDER BY` on a table expected to grow — add the index in the same Flyway migration that introduces the query pattern, not as an afterthought.

---

## 17. Dead Code & Module Boundary Enforcement

- Remove unused imports, unused private methods, and unused classes on sight — do not comment them out. Git preserves history.
- No feature package imports another feature package's `Repository`, `@Entity`, or package-private class directly (§1). Cross-feature calls go through the other feature's public service interface + DTOs.
- `common/` never imports from a feature package.
- Before adding a new Maven dependency, check whether an existing starter already covers the need, and confirm the addition doesn't duplicate functionality already provided by `spring-boot-starter-data-jpa` / `spring-boot-starter-data-jdbc` (see §5.2 note on the two currently coexisting).
- Every PR must build clean: `./mvnw clean verify` with no compiler warnings introduced by the change.

---

## 18. Code Style

- Run before every commit:

  ```bash
  ./mvnw spotless:apply
  ./mvnw clean verify
  ```

  (If Spotless/Checkstyle isn't yet configured in `pom.xml`, add it — a Maven project with no enforced formatter drifts fast across contributors. Until then, match the existing code's formatting exactly: 4-space indentation, one top-level type per file, braces on the same line.)
- Lombok usage is deliberate, not reflexive: `@RequiredArgsConstructor` for constructor injection, `@Getter`/`@Builder` where it removes real boilerplate, never `@Data` on an `@Entity` (§5.2). Don't let Lombok hide a design that should use records instead (DTOs, §7).
- Naming: `PascalCase` for classes, `camelCase` for methods/fields, `UPPER_SNAKE_CASE` for constants. Test-free naming symmetry still applies to production code: `PatientController` ↔ `PatientService` ↔ `PatientRepository` ↔ `Patient` — a reader should be able to guess the sibling class names.
- No wildcard imports (`import com.elevate.health_care.patient.*;`).

---

## 19. Build & Run

```bash
# Run the app locally (starts the Postgres container via Docker Compose support automatically)
./mvnw spring-boot:run

# Full build + verification
./mvnw clean verify

# Package a runnable jar
./mvnw clean package

# Build an OCI image (see HELP.md)
./mvnw spring-boot:build-image
```

- Local development relies on `compose.yaml` (Postgres) via Spring Boot's Docker Compose support — no manual `docker run` needed, but Docker itself must be running.
- Never commit a locally-generated `target/` artifact.

---

## 20. Check Before Building

Before implementing any new requirement:

1. Read `docs/01-project-overview.md` (create it on first non-trivial feature) for the architecture baseline.
2. If the task is in a feature, read that feature's section of `docs/03-api-reference.md`.
3. If the task touches the schema, read `docs/02-database-schema.md` and check the latest Flyway migration for the current shape of the affected table(s).
4. If the task touches auth/authorization, read `docs/04-security.md`.
5. Grep the codebase for existing services/repositories/mappers that might already cover the problem.
6. If something exists, extend or reuse it. Document in the relevant `docs/*.md` why an extension was preferred over a new implementation.
7. Only create a new implementation if the existing one cannot be extended without a breaking change. Flag the trade-off in the walkthrough.

---

## 21. Post-Task Documentation Updates

**Every task — feature, bug fix, refactor, one-line hot-fix, behaviour-changing answer to a question — ends with a documentation update.** No exceptions.

"The code compiles" is not "the task is done". The task is done when the docs match reality.

### What to update, always

1. **API reference (`docs/03-api-reference.md`).**
   - New, changed, or removed endpoint → update the method, path, request/response shape, status codes, and required role.
2. **Database schema (`docs/02-database-schema.md`).**
   - New Flyway migration → document the new table/column, the migration filename, and whether it's backward-compatible (§5.3).
3. **Security (`docs/04-security.md`).**
   - New role, permission, `@PreAuthorize` rule, or PHI-adjacent field → document it here.
4. **Project overview (`docs/01-project-overview.md`).**
   - New feature package, new external integration, new configuration profile → update the architecture summary.
5. **Documentation index (`docs/README.md`).**
   - New `docs/*.md` file → add a link under the correct section.
6. **Walkthrough (`docs/walkthroughs/YYYY-MM-DD_<slug>.md`).**
   - Required for every non-trivial task (§3). Update `docs/walkthroughs/README.md` with the new entry.

### Cross-cutting reminders

- If a change affects a documented **Golden Rule** — because it's now true, now false, or has gained an exception — update the rule where it's documented rather than letting it silently drift.
- If a change closes a previously-documented gap or limitation, remove that note rather than leaving stale limitations documented as current.
- If Claude notices any inconsistency between the code and the docs while working on an unrelated task, fix the docs as part of that PR. Drive-by documentation fixes are encouraged.

### Docs-update verification

Before committing:

```bash
git status docs/     # expect changes matching the task
git diff docs/       # quick review of the doc edits
```

If `git status docs/` shows no changes for a task that modified code or the API surface, stop and ask: "Did this task really not require a docs update?" — the default assumption is that it did.

---

## Quick Reference — Mandatory Actions Per Task

| Task Type                     | Plan & Approval | Migration        | Validation | Error Handling | Security Review | Logging Check | Commit | Walkthrough | Docs Update                                              |
| ------------------------------ | ---------------- | ----------------- | ---------- | --------------- | ---------------- | -------------- | ------ | ------------ | ---------------------------------------------------------- |
| New feature/endpoint           | ✅               | If schema change  | ✅         | ✅              | ✅                | ✅             | ✅     | ✅ Create    | ✅ API reference + schema (if any) + security (if any)     |
| New entity/table               | ✅               | ✅                 | —          | —                | ✅ (PHI review)   | —              | ✅     | ✅ Update    | ✅ `docs/02-database-schema.md`                            |
| New DTO / changed response     | ✅               | —                  | ✅         | —                | If PHI-adjacent  | —              | ✅     | ✅ Update    | ✅ `docs/03-api-reference.md`                              |
| New role / permission rule     | ✅               | —                  | —          | —                | ✅                | ✅             | ✅     | ✅ Update    | ✅ `docs/04-security.md`                                   |
| Bug fix                        | ✅               | If schema-related  | If related | If related       | If related        | If related     | ✅     | ✅ Update    | ✅ Relevant doc section — golden rule or gap closed         |
| Refactor                       | ✅               | If related         | If related | If related       | If related        | If related     | ✅     | ✅ Update    | ✅ Any doc whose examples/paths are now stale               |
| New configuration/secret       | ✅               | —                  | —          | —                | ✅                | —              | ✅     | ✅ Update    | ✅ `docs/01-project-overview.md` §config + `.env.example`  |
| Question that led to a change  | ✅               | If related         | If related | If related       | If related        | If related     | ✅     | ✅ Update    | ✅ Whichever doc was wrong/incomplete                       |
