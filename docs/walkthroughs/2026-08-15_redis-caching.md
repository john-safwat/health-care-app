# Walkthrough — Redis Caching Layer

**Date**: 2026-08-15  
**Scope**: Part 1 (Caching with Redis & Fail-Open Resilience)

---

## 1. Overview

Introduced a distributed Redis caching layer using `spring-boot-starter-data-redis` and `spring-boot-starter-cache`. Caching is applied strictly to high-volume, read-heavy query paths (`specialties`, `user-directory`, `doctor-profile`, `clinic-profile`, and `rating-summary`) with paired `@CacheEvict` mutations and fail-open resilience (`CacheErrorHandler`).

---

## 2. Changes Made

### A. Infrastructure & Dependencies
- Added `spring-boot-starter-data-redis` and `spring-boot-starter-cache` to `pom.xml`.
- Added `redis:7-alpine` container service to `compose.yaml`.
- Added `REDIS_HOST`, `REDIS_PORT`, and `REDIS_PASSWORD` to `.env.example` and `application.properties`.
- Configured `spring.cache.type=simple` in `src/test/resources/application.properties` for zero-external-dependency test execution.

### B. Configuration & Resilience (`com.elevate.health_care.common.config.CacheConfig`)
- Annotated with `@Configuration` and `@EnableCaching`.
- Configured `RedisCacheManager` with `GenericJackson2JsonRedisSerializer` and per-cache TTL policies:
  - `specialties`: 60 minutes
  - `user-directory`: 30 minutes
  - `doctor-profile`: 15 minutes
  - `clinic-profile`: 15 minutes
  - `rating-summary`: 15 minutes
- Implemented `CachingConfigurer` with custom `CacheErrorHandler` logging warnings on Redis connection or serialization errors to ensure the application falls back directly to the primary database rather than failing requests.

### C. Targeted Cache Integration
1. **`SpecialtyServiceImpl`**:
   - `@Cacheable` on `listActiveSpecialties`, `getSpecialtyById`, and `getSpecialtyByCode`.
   - `@CacheEvict(allEntries = true)` on `createSpecialty` and `updateSpecialty`.
2. **`UserDirectoryServiceImpl`**:
   - `@Cacheable` on single-user lookup `getUserSummary`.
   - Optimized batch `getUserSummaries`: checks cache per-ID, queries missing IDs only from the database, caches fetched results, and returns aggregated map.
3. **`DoctorProfileServiceImpl`**:
   - `@Cacheable` on `getMyProfile` and `getDoctorProfileById`.
   - `@CacheEvict` on `updateMyProfile`, `addCredential`, and `removeCredential`.
4. **`ClinicServiceImpl`**:
   - `@Cacheable` on `getClinicById`.
   - `@CacheEvict` on `updateClinic`, `approveClinic`, and `rejectClinic`.
5. **`ReviewServiceImpl`**:
   - `@Cacheable` on `getDoctorReviews` and `getClinicReviews`.
   - `@CacheEvict` on `createReview`, `deleteReview`, and `deleteReviewByAdmin`.

---

## 3. Verification & Test Results

- **`CacheConfigTest`**: Verified fail-open behavior of `CacheErrorHandler` across get/put/evict/clear errors.
- **`UserDirectoryServiceImplTest`**: Verified single lookup and batch cache-hit / repository-fetch logic.
- **Full Suite**: `./mvnw clean test` passed with **142/142 tests passing (0 failures, 0 errors, 0 skipped)**.
