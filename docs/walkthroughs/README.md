# Walkthroughs Index

- [2026-08-08 — Merge `ResponseUtils` into `BaseResponseBody`; dedupe builder boilerplate](2026-08-08_merge-responseutils-into-baseresponsebody.md) — the three static factories move onto `BaseResponseBody` itself, `ResponseUtils.java` is deleted, and `Success.Builder`/`Fail.Builder` now share their `code`/`status`/`message` fields via one base builder class.
- [2026-08-08 — Hand-written builders on `ResponseBody.Success` / `.Fail`](2026-08-08_response-body-builders.md) — additive `Builder<T>` static inner classes alongside the existing `ResponseUtils` static factories; no call sites change.
- [2026-08-08 — Convert all Kotlin sources to Java; remove Kotlin toolchain](2026-08-08_kotlin-to-java-conversion.md) — every `.kt` file rewritten or deleted, `kotlin-maven-plugin` removed from `pom.xml`, the duplicate `maven-compiler-plugin` execution that was silently dropping Lombok is fixed.
- [2026-08-08 — JPA auditing `BaseEntity` + retire `TranslationResolver`](2026-08-08_jpa-auditing-base-entity.md) — `@MappedSuperclass` carrying `createdAt`/`updatedAt`/`createdBy`/`updatedBy` onto every future entity; `TranslationResolver` and its test retired.
- [2026-08-08 — Localization (i18n) foundation](2026-08-08_i18n-localization-foundation.md) — `Accept-Language`-driven English/Arabic system messages, automatic Bean Validation message localization, `spring-boot-starter-validation` added, documented domain-data translation pattern.
- [2026-08-07 — Error response envelope](2026-08-07_error-response-envelope.md) — `ResponseUtils` sealed `Success`/`Fail` envelope + `HealthCareExceptionHandler` refactor to match it.
- [2026-08-07 — Docker deployment image](2026-08-07_docker-deployment-image.md) — multi-stage Dockerfile, `.dockerignore`, `.env.example` for VPS deployment.
- [2026-08-06 — Application-level update logging](2026-08-06_application-level-update-logging.md) — AOP-based write-operation logging, correlation IDs, readable + persisted log format.
