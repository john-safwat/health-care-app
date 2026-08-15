# Walkthrough — Auth-Flow Emails & Forgot-Password OTP Flow

**Date**: 2026-08-15  
**Scope**: Auth-flow emails (Login alerts, Registration welcome), Password Reset OTP lifecycle, Anti-Enumeration, and Session Revocation

---

## 1. Overview

Implemented domain-event-driven emails across authentication lifecycles (login security notices and registration welcome messages) and built the complete forgot-password and reset-password OTP mechanism with brute-force prevention, cryptographic hashing, anti-enumeration protections, and session revocation.

---

## 2. Changes Made

### A. Auth Domain Events & Asynchronous Email Listener (`features/notification/`)
- **`AuthDomainEvent`**: Record payload `(userId, email, name, eventType, subject, message)`.
- **`NotificationType`**: Added `AUTH_LOGIN`, `AUTH_REGISTER`, `AUTH_PASSWORD_RESET_OTP`, and `AUTH_PASSWORD_RESET_SUCCESS`.
- **`AuthNotificationListener`**: Listens via `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` with `@Async("notificationExecutor")`, dispatching to `MessageDispatcher`.
- **`MessagingProperties`**: Updated default routing map to dispatch `AUTH_LOGIN` to `[EMAIL]`, `AUTH_REGISTER` to `[IN_APP, EMAIL]`, `AUTH_PASSWORD_RESET_OTP` to `[EMAIL]`, and `AUTH_PASSWORD_RESET_SUCCESS` to `[IN_APP, EMAIL]`.

### B. Password Reset OTP Entity, Migration & Repository (`features/auth/`)
- **Flyway Migration `V12__create_password_reset_otp_table.sql`**: Creates `password_reset_otps` table with index on `(user_id, used, expires_at)`.
- **`PasswordResetOtp` Entity**: Carries `id`, `user` (`@ManyToOne`), `otpHash` (SHA-256 Base64), `expiresAt`, `used`, `attemptCount`, and `createdAt`.
- **`PasswordResetOtpRepository`**: Provides queries for finding active OTPs, checking hourly rate limits, and invalidating prior unused OTPs.
- **`RefreshTokenRepository.revokeAllByUserId`**: Added `@Modifying` bulk session revocation query.

### C. Forgot-Password & Reset-Password Endpoints & Security
- **`POST /api/v1/auth/forgot-password` (`ForgotPasswordRequest`)**:
  - Unconditional `204 No Content` response (anti-enumeration).
  - Rate limited to maximum 3 OTP requests per hour per account.
  - Generates 6-digit numeric OTP with `java.security.SecureRandom`.
  - Raw OTP is never logged or stored in plaintext; stored as SHA-256 Base64 hash with 10-minute expiry.
  - Publishes `AuthDomainEvent` to email the OTP.
- **`POST /api/v1/auth/reset-password` (`ResetPasswordRequest`)**:
  - Validates OTP against stored hash (invalidates after 5 failed attempts).
  - Enforces `@SecurePassword` (complexity + HIBP pwned password validation).
  - Updates user's password with BCrypt.
  - Automatically revokes all active refresh tokens for the user (`revokeAllByUserId`).
  - Publishes confirmation email domain event.
- **`SecurityConstants.publicApis()`**: Added `/v1/auth/forgot-password` and `/v1/auth/reset-password`.

---

## 3. Verification & Test Results

- **`AuthNotificationListenerTest`**: Verified event mapping to `MessageDispatcher`.
- **`AuthServiceTest`**: Verified login event dispatch, registration welcome event dispatch, forgot-password anti-enumeration, OTP rate limiting, OTP invalidation on wrong/expired codes, lockout on 5 failed attempts, password update, and session revocation.
- **`AuthControllerTest`**: Verified `200`, `204`, and `400` status codes and envelopes across `/login`, `/forgot-password`, and `/reset-password`.
- **Full Suite**: `./mvnw clean test` passed with **166/166 tests passing (0 failures, 0 errors, 0 skipped)**.
