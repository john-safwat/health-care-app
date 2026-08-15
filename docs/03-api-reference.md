# API Reference

All endpoints are versioned under `/api/v1`. Every response body is a `BaseResponseBody` envelope (`code`/`status`/`message`/`data` on success, `code`/`status`/`message`/`errors` on failure) — see [01-project-overview.md](01-project-overview.md). Empty body responses (`204 No Content`) are eliminated across the system; all successful operations return `200 OK` (or `201 Created`) with a structured JSON envelope (`data: null` for void operations).

**Note on `/api` prefix:** `server.servlet.context-path=/api` (`application.properties`) already prefixes every mapping — every `@RequestMapping`/`@GetMapping`/etc. in the controllers is written *without* `/api` (e.g. `@RequestMapping("/v1/patients")`), and the container adds it back. This reference always shows the effective, client-facing path (with `/api`), matching what a caller actually requests.

Every endpoint except those under **Auth** requires a valid `Authorization: Bearer <jwt>` header (`SecurityConfig`'s `.anyRequest().authenticated()`) **and** the listed role (`@PreAuthorize`, enforced via `@EnableMethodSecurity` — see [04-security.md](04-security.md)).

`{id}` path variables are opaque UUIDs — never PHI (CLAUDE.md §11). Every DTO below carries `@Size`/element/list-length bounds beyond what's shown here (anti-abuse caps, not business rules) — see the DTO source in `features/*/dto/` for the exact numbers; this reference lists only presence/type/business constraints.

## Auth (`features/auth/`)

No role required except where noted — `login`, `refresh`, `logout`, `register/patient`, `register/doctor`, `forgot-password`, `verify-otp`, and `reset-password` are public (`SecurityConstants.publicApis()`); `register/clinic-admin` and `register/admin` require an authenticated `ADMIN` (`@PreAuthorize`, per-method — not self-service).

| Method | Path | Request body | Response body | Status | Role |
|---|---|---|---|---|---|
| POST | `/api/v1/auth/login` | `LoginRequest` | `AuthResponse` | 200 | — |
| POST | `/api/v1/auth/refresh` | `RefreshTokenRequest` | `AuthResponse` | 200 | — |
| POST | `/api/v1/auth/logout` | `RefreshTokenRequest` | `void` | 200 | — |
| POST | `/api/v1/auth/forgot-password` | `ForgotPasswordRequest` | `void` | 200 | — |
| POST | `/api/v1/auth/verify-otp` | `VerifyOtpRequest` | `VerifyOtpResponse` | 200 | — |
| POST | `/api/v1/auth/reset-password` | `ResetPasswordRequest` | `void` | 200 | — |
| POST | `/api/v1/auth/register/patient` | `RegisterPatientRequest` | `AuthResponse` | 201 (`Location: /api/v1/patients/me`) | — |
| POST | `/api/v1/auth/register/doctor` | `RegisterDoctorRequest` | `AuthResponse` | 201 (`Location: /api/v1/doctors/me`) | — |
| POST | `/api/v1/auth/register/clinic-admin` | `RegisterClinicAdminRequest` | `AuthResponse` | 201 | `ADMIN` |
| POST | `/api/v1/auth/register/admin` | `RegisterAdminRequest` | `AuthResponse` | 201 (`Location: /api/v1/admins/me`) | `ADMIN` |

```
AuthResponse(userId, email, name, roles: Set<UserRoles>, accessToken, refreshToken)
LoginRequest(email: @NotBlank @Email, password: @NotBlank @Size(max=72))
RefreshTokenRequest(refreshToken: @NotBlank)
ForgotPasswordRequest(email: @NotBlank @Email)
VerifyOtpRequest(email: @NotBlank @Email, otp: @NotBlank @Pattern(regexp = "^\\d{6}$"))
VerifyOtpResponse(resetToken, expiresInSeconds)
ResetPasswordRequest(resetToken: @NotBlank, newPassword: @SecurePassword)

RegisterPatientRequest(name, email, phone, password: @SecurePassword, dob: @Past, allergies: List<String>)
RegisterDoctorRequest(name, email, phone, password, bio, specialties: List<String>,
                       pricePerVisit: @NotNull @Positive @Digits(8,2),
                       credentials: @NotEmpty List<CredentialInput{title: @NotBlank, issuer, year: @Min(1900)}>)
RegisterClinicAdminRequest(name, email, phone, password, permissionsLevel: @NotBlank)
RegisterAdminRequest(name, email, phone, password, department: @NotBlank, permissionsLevel: @NotBlank)
```

- `accessToken` — short-lived JWT, sent as `Authorization: Bearer <accessToken>` on every other endpoint.
- `refreshToken` — longer-lived JWT, used only against `/refresh`; tracked server-side (`RefreshToken` entity, see [02-database-schema.md](02-database-schema.md)) so it can be revoked before its natural expiry.
- `/refresh` **rotates**: the presented refresh token is revoked and a new access+refresh pair is minted and returned. Presenting an already-rotated (or unknown/logged-out) refresh token a second time is rejected as reuse — `InvalidCredentialsException` (401), same as any other failed auth.
- `/logout` revokes the presented refresh token. Idempotent — an unknown or already-revoked token is not an error, returns `200 OK` with `BaseResponseBody<Void>`.
- `/forgot-password`: Anti-enumeration design returns `200 OK` unconditionally whether the account exists or not. Issues a 6-digit numeric OTP with 10-minute expiry (rate-limited to 3 requests/hour/account) sent via localized HTML email.
- `/verify-otp`: Verifies 6-digit OTP against stored SHA-256 hash (maximum 5 wrong attempts per OTP). Upon successful verification, consumes the OTP and issues a single-use, high-entropy 32-byte opaque `resetToken` with a 10-minute TTL.
- `/reset-password`: Validates the `resetToken` against stored SHA-256 hash. Updates the user's password to `newPassword` (enforced via `@SecurePassword`), revokes all active refresh tokens for the user, single-use invalidates the reset token, and sends a confirmation alert email.
- `password` on `LoginRequest` is capped at 72 chars but not run through the full `@SecurePassword` complexity/HIBP policy — a stored password may predate that policy and must still authenticate.
- `SecurePassword` (registration and reset-password DTOs) additionally caps length at 72 chars (`BCryptPasswordEncoder`'s hard hashing limit) and runs the HIBP-compromise check — see [04-security.md](04-security.md).

## Patient (`features/patient/`)

Self-service only: `patientId` is always the authenticated principal's id (`PatientProfile.id == AppUser.id` via `@MapsId`) — a patient can only read/write their own profile and dependents. Required role: `PATIENT`.

| Method | Path | Request body | Response body | Status |
|---|---|---|---|---|
| GET | `/api/v1/patients/me` | — | `PatientProfileResponse` | 200 |
| PATCH | `/api/v1/patients/me` | `PatientProfileUpdateRequest` | `PatientProfileResponse` | 200 |
| POST | `/api/v1/patients/me/dependents` | `DependentRequest` | `DependentResponse` | 201 (`Location` header) |
| PATCH | `/api/v1/patients/me/dependents/{dependentId}` | `DependentRequest` | `DependentResponse` | 200 |
| DELETE | `/api/v1/patients/me/dependents/{dependentId}` | — | `void` | 200 |

```
PatientProfileResponse(id, name, email, phone, dob, allergies: List<String>, insurance: InsuranceResponse, dependents: List<DependentResponse>)
InsuranceResponse(providerName, policyNumber, groupNumber, validUntil)
DependentResponse(id, name, dob, relationship: DependentRelationship)

PatientProfileUpdateRequest(dob: @Past LocalDate, allergies: List<String>, insurance: InsuranceRequest)
InsuranceRequest(providerName, policyNumber, groupNumber, validUntil)
DependentRequest(name: @NotBlank, dob: @NotNull @Past, relationship: @NotNull DependentRelationship)
```

`name`/`email`/`phone` come from the linked `AppUser` — account-level fields, not editable through this profile (no account-edit endpoint exists yet).

## Doctor (`features/doctor/`)

Self-service only: `doctorId` is always the authenticated principal's id (`DoctorProfile.id == AppUser.id` via `@MapsId`). Required role: `DOCTOR`.

| Method | Path | Request body | Response body | Status |
|---|---|---|---|---|
| GET | `/api/v1/doctors/me` | — | `DoctorProfileResponse` | 200 |
| PATCH | `/api/v1/doctors/me` | `DoctorProfileUpdateRequest` | `DoctorProfileResponse` | 200 |
| POST | `/api/v1/doctors/me/credentials` | `CredentialRequest` | `CredentialResponse` | 201 (`Location` header) |
| DELETE | `/api/v1/doctors/me/credentials/{credentialId}` | — | `void` | 200 |
| GET | `/api/v1/doctors/me/affiliations` | — | `List<DoctorAffiliationResponse>` | 200 |
| POST | `/api/v1/doctors/me/affiliations/{id}/respond` | `AffiliationResponseRequest` | `DoctorAffiliationResponse` | 200 |

```
DoctorProfileResponse(id, name, email, phone, bio, specialties: List<String>, pricePerVisit, credentials: List<CredentialResponse>)
CredentialResponse(id, title, issuer, year)
DoctorAffiliationResponse(affiliationId, doctorId, doctorName, doctorEmail, clinicId, clinicName, status, invitedAt, respondedAt)

DoctorProfileUpdateRequest(bio, specialties: List<String>, pricePerVisit: @Positive BigDecimal)
CredentialRequest(title: @NotBlank, issuer, year)
AffiliationResponseRequest(accept: @NotNull Boolean)
```

`name`/`email`/`phone` come from the linked `AppUser`. `pricePerVisit`/`bio`/`specialties` are the only self-editable flat fields; credentials are add/remove only (no in-place edit) through the sub-resource endpoints.

## Clinic (`features/clinic/`)

Public and administrative endpoints for clinic entities and doctor affiliations.

| Method | Path | Request body | Response body | Status | Role |
|---|---|---|---|---|---|
| POST | `/api/v1/clinics` | `CreateClinicRequest` | `ClinicResponse` | 201 (`Location` header) | `ADMIN` |
| GET | `/api/v1/clinics/{id}` | — | `ClinicResponse` | 200 | Public |
| PATCH | `/api/v1/clinics/{id}` | `UpdateClinicRequest` | `ClinicResponse` | 200 | `CLINIC_ADMIN` (assigned to clinic) |
| GET | `/api/v1/clinics/{id}/doctors` | — | `List<DoctorAffiliationResponse>` | 200 | Public |

```
CreateClinicRequest(name: @NotBlank, address: AddressDto, phone, facilities: List<String>, photos: List<String>, specialties: List<String>, workingHours: List<WorkingHoursDto>, timezone)
UpdateClinicRequest(name, address: AddressDto, phone, facilities: List<String>, photos: List<String>, specialties: List<String>, workingHours: List<WorkingHoursDto>, timezone)
ClinicResponse(id, name, address, phone, facilities, photos, specialties, workingHours, ratingAvg, approvalStatus, timezone, createdAt, updatedAt)
AddressDto(street, city, state, postalCode, country, lat, lng)
WorkingHoursDto(dayOfWeek: @NotNull DayOfWeek, openTime: @NotNull LocalTime, closeTime: @NotNull LocalTime)
```

## Admin & Clinic Admin (`features/admin/`)

### Platform Admin (`/api/v1/admins`)
Platform overview, clinic approval moderation, user directory, and self-service admin profile. Required role: `ADMIN`.

| Method | Path | Request body | Response body | Status |
|---|---|---|---|---|
| GET | `/api/v1/admins/me` | — | `AdminProfileResponse` | 200 |
| PATCH | `/api/v1/admins/me` | `AdminProfileUpdateRequest` | `AdminProfileResponse` | 200 |
| GET | `/api/v1/admins/dashboard/stats` | — | `DashboardStatsResponse` | 200 |
| GET | `/api/v1/admins/clinics` | — (`status`, `pageable`) | `Page<ClinicResponse>` | 200 |
| PATCH | `/api/v1/admins/clinics/{id}/approve` | — | `ClinicResponse` | 200 |
| PATCH | `/api/v1/admins/clinics/{id}/reject` | `ClinicApprovalRequest` | `ClinicResponse` | 200 |
| GET | `/api/v1/admins/users` | — (`role`, `search`, `pageable`) | `Page<UserSummaryResponse>` | 200 |
| DELETE | `/api/v1/admins/reviews/{id}` | — | `void` | 200 |

### Clinic Admin (`/api/v1/clinic-admins`)
Scoped to the authenticated clinic admin's assigned clinic. Required role: `CLINIC_ADMIN`.

| Method | Path | Request body | Response body | Status |
|---|---|---|---|---|
| GET | `/api/v1/clinic-admins/me` | — | `ClinicAdminProfileResponse` | 200 |
| PATCH | `/api/v1/clinic-admins/me` | `ClinicAdminProfileUpdateRequest` | `ClinicAdminProfileResponse` | 200 |
| POST | `/api/v1/clinic-admins/me/clinic/doctors/invite` | `InviteDoctorRequest` | `DoctorAffiliationResponse` | 201 |
| DELETE | `/api/v1/clinic-admins/me/clinic/doctors/{doctorId}` | — | `void` | 200 |

```
AdminProfileResponse(id, name, email, phone, department, permissionsLevel)
AdminProfileUpdateRequest(department)
DashboardStatsResponse(totalPatients, totalDoctors, totalClinics, pendingClinics, totalReservations, totalReviews, totalRevenue, reservationsByStatus)
UserSummaryResponse(id, name, email, phone, role, createdAt)
ClinicApprovalRequest(reason)
ClinicAdminProfileResponse(id, name, email, phone, permissionsLevel, clinicId)
ClinicAdminProfileUpdateRequest(permissionsLevel)
InviteDoctorRequest(doctorEmail: @NotBlank @Email)
```

## Specialty (`features/specialty/`)

Public catalog and administrative endpoints for medical specialties.

| Method | Path | Request body | Response body | Status | Role |
|---|---|---|---|---|---|
| GET | `/api/v1/specialties` | — | `List<SpecialtyResponse>` | 200 | Public (`Accept-Language` localized) |
| GET | `/api/v1/specialties/{id}` | — | `SpecialtyResponse` | 200 | Public (`Accept-Language` localized) |
| POST | `/api/v1/specialties` | `CreateSpecialtyRequest` | `SpecialtyDetailResponse` | 201 (`Location` header) | `ADMIN` |
| PATCH | `/api/v1/specialties/{id}` | `UpdateSpecialtyRequest` | `SpecialtyDetailResponse` | 200 | `ADMIN` |

```
CreateSpecialtyRequest(code: @NotBlank @Pattern, nameEn: @NotBlank, nameAr: @NotBlank, descriptionEn, descriptionAr, iconUrl, isActive)
UpdateSpecialtyRequest(nameEn, nameAr, descriptionEn, descriptionAr, iconUrl, isActive)
SpecialtyResponse(id, code, name, description, iconUrl, isActive)
SpecialtyDetailResponse(id, code, nameEn, nameAr, descriptionEn, descriptionAr, iconUrl, isActive, createdAt, updatedAt)
```

## Availability & Doctor Schedules (`features/availability/`)

Doctor schedule management and public slot calculation.

| Method | Path | Request body | Response body | Status | Role |
|---|---|---|---|---|---|
| GET | `/api/v1/doctors/me/schedules` | — | `List<ScheduleResponse>` | 200 | `DOCTOR` |
| POST | `/api/v1/doctors/me/schedules` | `CreateScheduleRequest` | `ScheduleResponse` | 201 (`Location` header) | `DOCTOR` |
| DELETE | `/api/v1/doctors/me/schedules/{id}` | — | `void` | 200 | `DOCTOR` |
| GET | `/api/v1/doctors/me/schedules/overrides` | — | `List<ScheduleOverrideResponse>` | 200 | `DOCTOR` |
| POST | `/api/v1/doctors/me/schedules/overrides` | `CreateScheduleOverrideRequest` | `ScheduleOverrideResponse` | 201 (`Location` header) | `DOCTOR` |
| DELETE | `/api/v1/doctors/me/schedules/overrides/{id}` | — | `void` | 200 | `DOCTOR` |
| GET | `/api/v1/availability/doctors/{doctorId}` | — | `List<AvailableSlotDto>` | 200 | Public |

```
CreateScheduleRequest(clinicId, dayOfWeek: @NotNull DayOfWeek, startTime: @NotNull LocalTime, endTime: @NotNull LocalTime, slotDurationMinutes: @Min(5) @Max(240))
ScheduleResponse(id, doctorId, clinicId, dayOfWeek, startTime, endTime, slotDurationMinutes, isActive)
CreateScheduleOverrideRequest(clinicId, overrideDate: @NotNull LocalDate, isUnavailable, customStartTime, customEndTime, reason)
ScheduleOverrideResponse(id, doctorId, clinicId, overrideDate, isUnavailable, customStartTime, customEndTime, reason, createdAt)
AvailableSlotDto(date, startTime, endTime, doctorId, clinicId)
```

## Search (`features/availability/`)

Multi-criteria public search for doctors and clinics powered by DB-level JPA Specifications and pagination (`page`, `size`, `sort`).

| Method | Path | Query Parameters | Response body | Status | Role |
|---|---|---|---|---|---|
| GET | `/api/v1/search/doctors` | `query`, `specialty`, `clinicId`, `city`, `minPrice`, `maxPrice`, `availableDate`, `pageable` | `Page<DoctorSearchResult>` | 200 | Public |
| GET | `/api/v1/search/clinics` | `query`, `specialty`, `city`, `pageable` | `Page<ClinicSearchResult>` | 200 | Public |

```
DoctorSearchResult(doctorId, name, email, phone, bio, specialties: List<String>, pricePerVisit, affiliatedClinicIds: List<UUID>)
ClinicSearchResult(clinicId, name, address: AddressDto, phone, specialties: List<String>, facilities: List<String>, ratingAvg)
```

## Reservations & Appointments (`features/reservation/`)

Patient appointment booking, doctor schedule review, and clinic appointment management with DB pagination.

| Method | Path | Request body | Response body | Status | Role |
|---|---|---|---|---|---|
| POST | `/api/v1/patients/me/reservations` | `CreateReservationRequest` | `ReservationResponse` | 201 (`Location` header) / 409 Conflict | `PATIENT` |
| GET | `/api/v1/patients/me/reservations` | — (`status`, `pageable`) | `Page<ReservationResponse>` | 200 | `PATIENT` |
| GET | `/api/v1/patients/me/reservations/{id}` | — | `ReservationResponse` | 200 | `PATIENT` |
| POST | `/api/v1/patients/me/reservations/{id}/cancel` | `CancelReservationRequest` | `ReservationResponse` | 200 | `PATIENT` |
| GET | `/api/v1/doctors/me/reservations` | — (`date`, `status`, `pageable`) | `Page<ReservationResponse>` | 200 | `DOCTOR` |
| PATCH | `/api/v1/doctors/me/reservations/{id}/status` | `UpdateReservationStatusRequest` | `ReservationResponse` | 200 | `DOCTOR` |
| GET | `/api/v1/clinic-admins/me/clinic/reservations` | — (`date`, `status`, `pageable`) | `Page<ReservationResponse>` | 200 | `CLINIC_ADMIN` |
| PATCH | `/api/v1/clinic-admins/me/clinic/reservations/{id}/status` | `UpdateReservationStatusRequest` | `ReservationResponse` | 200 | `CLINIC_ADMIN` |

```
CreateReservationRequest(doctorId: @NotNull UUID, clinicId: UUID, dependentId: UUID, reservationType: @NotNull ReservationType, appointmentDate: @NotNull LocalDate, startTime: @NotNull LocalTime, endTime: @NotNull LocalTime, notes: @Size(max=2000))
ReservationResponse(id, patientId, patientName, patientPhone, dependentId, dependentName, doctorId, doctorName, clinicId, clinicName, reservationType, status, appointmentDate, startTime, endTime, price, notes, cancellationReason, cancelledBy, createdAt, updatedAt)
CancelReservationRequest(reason: @Size(max=500))
UpdateReservationStatusRequest(status: @NotNull ReservationStatus, reason: @Size(max=500))
```

## Notifications (`features/notification/`)

In-app user notification center and domain event alerts.

| Method | Path | Query Parameters | Response body | Status | Role |
|---|---|---|---|---|---|
| GET | `/api/v1/notifications` | `unreadOnly` (boolean), `pageable` | `Page<NotificationResponse>` | 200 | Authenticated |
| GET | `/api/v1/notifications/unread-count` | — | `UnreadCountResponse` | 200 | Authenticated |
| PATCH | `/api/v1/notifications/{id}/read` | — | `NotificationResponse` | 200 | Authenticated |
| PATCH | `/api/v1/notifications/read-all` | — | `void` | 200 | Authenticated |

```
NotificationResponse(id, recipientId, title, message, notificationType, referenceId, isRead, readAt, createdAt)
UnreadCountResponse(unreadCount: long)
```

## Reviews & Ratings (`features/review/`)

Verified patient consultation reviews and ratings for doctors and clinics.

| Method | Path | Request body | Response body | Status | Role |
|---|---|---|---|---|---|
| POST | `/api/v1/patients/me/reviews` | `CreateReviewRequest` | `ReviewResponse` | 201 (`Location` header) | `PATIENT` |
| GET | `/api/v1/patients/me/reviews` | — (`pageable`) | `Page<ReviewResponse>` | 200 | `PATIENT` |
| DELETE | `/api/v1/patients/me/reviews/{id}` | — | `void` | 200 | `PATIENT` |
| GET | `/api/v1/reviews/doctors/{doctorId}` | — (`pageable`) | `ReviewSummaryResponse` | 200 | Public |
| GET | `/api/v1/reviews/clinics/{clinicId}` | — (`pageable`) | `ReviewSummaryResponse` | 200 | Public |

```
CreateReviewRequest(reservationId: @NotNull UUID, rating: @NotNull @Min(1) @Max(5) Integer, comment: @Size(max=2000), isAnonymous: boolean)
ReviewResponse(id, reservationId, patientId, patientName, doctorId, doctorName, clinicId, clinicName, rating, comment, isAnonymous, createdAt)
ReviewSummaryResponse(averageRating: double, totalReviews: long, reviews: Page<ReviewResponse>)
```

## Telemedicine & Consultation Chat (`features/telemedicine/`)

Real-time telemedicine video consultation sessions and in-room chat messages. Restricted to consultation participants (patient and doctor).

| Method | Path | Request body | Response body | Status | Role |
|---|---|---|---|---|---|
| GET | `/api/v1/telemedicine/sessions/reservation/{reservationId}` | — | `TelemedicineSessionResponse` | 200 | Authenticated Participant |
| POST | `/api/v1/telemedicine/sessions/{id}/start` | — | `TelemedicineSessionResponse` | 200 | Authenticated Participant |
| POST | `/api/v1/telemedicine/sessions/{id}/end` | — | `TelemedicineSessionResponse` | 200 | Authenticated Participant |
| GET | `/api/v1/telemedicine/sessions/{id}/messages` | — (`pageable`) | `Page<TelemedicineMessageResponse>` | 200 | Authenticated Participant |
| POST | `/api/v1/telemedicine/sessions/{id}/messages` | `SendMessageRequest` | `TelemedicineMessageResponse` | 201 (`Location` header) | Authenticated Participant |

```
SendMessageRequest(content: @NotBlank String, attachmentUrl: String)
TelemedicineSessionResponse(id, reservationId, doctorId, doctorName, patientId, patientName, roomId, sessionStatus, startedAt, endedAt, createdAt)
TelemedicineMessageResponse(id, sessionId, senderId, senderName, content, attachmentUrl, sentAt, isRead)
```

## Payments & Transactions (`features/payment/`)

Consultation reservation payments, transaction history, and admin refund management.

| Method | Path | Request body | Response body | Status | Role |
|---|---|---|---|---|---|
| POST | `/api/v1/patients/me/payments/checkout` | `CheckoutRequest` | `PaymentResponse` | 201 (`Location` header) | `PATIENT` |
| GET | `/api/v1/patients/me/payments` | — (`pageable`) | `Page<PaymentResponse>` | 200 | `PATIENT` |
| GET | `/api/v1/payments/reservation/{reservationId}` | — | `PaymentResponse` | 200 | Authenticated Participant |
| GET | `/api/v1/admins/payments` | — (`pageable`) | `Page<PaymentResponse>` | 200 | `ADMIN` |
| POST | `/api/v1/admins/payments/{id}/refund` | `RefundRequest` | `PaymentResponse` | 200 | `ADMIN` |

```
CheckoutRequest(reservationId: @NotNull UUID, paymentMethod: @NotNull PaymentMethod)
RefundRequest(reason: @Size(max=500) String)
PaymentResponse(id, reservationId, patientId, patientName, amount, currency, paymentMethod, paymentStatus, transactionReference, refundReason, createdAt, updatedAt)
```

## Error responses

Every handled exception maps to a `BaseResponseBody.Fail` envelope via `HealthCareExceptionHandler`:

| Exception | Status | Localized message key |
|---|---|---|
| `EntityNotFoundException` | 404 | `error.entityNotFound` |
| `MethodArgumentNotValidException` (`@Valid` failure) | 400 | `error.validation` (+ field `errors`) |
| `AuthenticationException` | 401 | `error.unauthorized` |
| `AccessDeniedException` (wrong role) | 403 | `error.forbidden` |

## Not built yet (tracked, out of scope of this pass)

- Refresh-token cleanup job.
