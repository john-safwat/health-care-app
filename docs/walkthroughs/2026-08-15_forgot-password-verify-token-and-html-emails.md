# 2026-08-15 — 3-Step Password Recovery, Localized HTML Emails & No-Empty-Body Envelopes

## Overview

This release completes three major architectural enhancements:
1. **3-Step Password Recovery with Opaque Reset Token**: Upgrades the authentication recovery pipeline from a 2-step direct OTP reset to an industry-standard 3-step session flow (`/forgot-password` -> `/verify-otp` -> `/reset-password`).
2. **Localized HTML Emails with Plain-Text Fallback & RTL Support**: Introduces Thymeleaf-driven responsive HTML email templates with dynamic Arabic RTL/LTR direction, brand formatting, and publish-time locale capture across async event boundaries.
3. **Universal Elimination of Empty-Body (`204 No Content`) Responses**: Converts all 7 void controller endpoints across the entire codebase to return `200 OK` wrapped in structured `BaseResponseBody<Void>` envelopes (`data: null`), and wires `RestAuthenticationEntryPoint` and `RestAccessDeniedHandler` to ensure filter-level 401 and 403 errors are structured as `BaseResponseBody.Fail` JSON responses.

---

## Key Changes

### 1. Database Schema & Flyway Migration (`V13`)
- Added `V13__add_reset_token_to_password_reset_otps.sql` extending `password_reset_otps` with:
  - `verified BOOLEAN NOT NULL DEFAULT FALSE`
  - `reset_token_hash VARCHAR(64)` (SHA-256 Base64 hash of issued opaque 32-byte reset token)
  - `reset_token_expires_at TIMESTAMP WITH TIME ZONE` (10-minute TTL)
  - Index `idx_password_reset_otps_reset_token` on `(reset_token_hash)`
- Updated `PasswordResetOtp` JPA entity and `PasswordResetOtpRepository` with `findByResetTokenHashAndVerifiedTrue`.

### 2. 3-Step Password Recovery Flow
- **Step 1 (`POST /api/v1/auth/forgot-password`)**: Validates rate limits (3 requests/hour/user), burns active OTPs, generates cryptographically secure 6-digit numeric OTP, stores SHA-256 hash, dispatches localized HTML email. Anti-enumeration returns `200 OK` with `BaseResponseBody<Void>`.
- **Step 2 (`POST /api/v1/auth/verify-otp`)**: Validates 6-digit OTP against stored hash with 5-attempt rate limit lockout. Marks OTP as verified and consumed (`used = true`), generates 32-byte Base64URL opaque reset token, persists token hash with 10-minute TTL, and returns `200 OK` with `VerifyOtpResponse(resetToken, expiresInSeconds: 600)`.
- **Step 3 (`POST /api/v1/auth/reset-password`)**: Validates `resetToken` against `findByResetTokenHashAndVerifiedTrue` and expiry. Encodes new password (enforced with `@SecurePassword` validator), single-use invalidates token (nulls hash/expiry), revokes all user refresh tokens (`RefreshTokenRepository.revokeAllByUserId`), and sends password reset confirmation email.

### 3. Localized HTML Emails via Thymeleaf
- Added `spring-boot-starter-thymeleaf` dependency to `pom.xml`.
- Captured `LocaleContextHolder.getLocale()` on request thread at event publish time (`AuthDomainEvent`) to survive `@Async` thread context switching.
- Created Thymeleaf email templates under `src/main/resources/templates/email/`:
  - `fragments/layout.html`: Shared card layout, header, footer, copyright, and dynamic RTL (`dir="rtl" lang="ar"`) when `#locale.language == 'ar'`.
  - `otp-code.html`: Large styled OTP code container with expiry note.
  - `welcome.html`: Welcome message for new accounts.
  - `login-alert.html`: Security sign-in advisory.
  - `password-reset-success.html`: Password changed notice and security alert.
- Updated `EmailMessageSender` to render HTML templates via `ITemplateEngine` and send multipart `MimeMessage` with plain-text fallback.

### 4. No-Empty-Body Responses & Filter Security Envelopes
- Converted all 7 `204 No Content` endpoints to `200 OK` with `BaseResponseBody<Void>`:
  - `POST /api/v1/auth/logout`
  - `POST /api/v1/auth/forgot-password`
  - `DELETE /api/v1/patients/me/dependents/{id}`
  - `DELETE /api/v1/doctors/me/credentials/{id}`
  - `DELETE /api/v1/clinic-admins/me/clinic/doctors/{id}`
  - `DELETE /api/v1/doctors/me/schedules/{id}`
  - `DELETE /api/v1/doctors/me/schedules/overrides/{id}`
- Implemented `RestAuthenticationEntryPoint` (401) and `RestAccessDeniedHandler` (403) in `common/security/` routing filter-level rejections to `HealthCareExceptionHandler` via `HandlerExceptionResolver`.
- Updated `CLAUDE.md` §8 to forbid `204 No Content` across the project.

---

## Verification & Test Results

- Added and updated comprehensive unit and integration tests across:
  - `AuthControllerTest` (verifying `/verify-otp`, new `/reset-password` DTO, and 200 envelopes)
  - `AuthServiceTest` (verifying `verifyOtp`, token issuance, single-use invalidation, lockout, and password reset)
  - `EmailMessageSenderTest` (verifying HTML template rendering and plain-text fallback)
  - `AuthNotificationListenerTest` (verifying localized string resolution and context propagation)
  - `ClinicAdminControllerTest`, `DoctorScheduleControllerTest`, `PatientProfileControllerTest`, `DoctorProfileControllerTest` (verifying 200 envelopes on delete operations)
  - `SecurityEnvelopeTest` (verifying 401 & 403 filter exceptions produce JSON error envelopes)
- Executed `./mvnw clean verify`:
  - **179 tests executed, 0 failures, 0 errors**.
  - Maven build, Checkstyle, and Spring Boot repackage all succeeded cleanly.
