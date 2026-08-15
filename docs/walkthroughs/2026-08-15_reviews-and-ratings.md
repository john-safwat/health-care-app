# 2026-08-15 — Reviews & Ratings

## Summary
Implemented Phase 6 of the platform scope: introduced the `features/review/` vertical slice with `Review` aggregate root (patient, doctor, clinic, completed reservation reference, 1-5 rating, comment, anonymity flag, timestamps). Added `V7__create_review_tables.sql` Flyway migration creating `reviews` table and doctor/clinic composite rating indexes. Implemented `ReviewService` with completion verification and duplicate-review prevention, `PatientReviewController` (`/v1/patients/me/reviews`), and `PublicReviewController` (`/v1/reviews/**`) with calculated aggregate ratings.

## Files changed

### Database & Migrations
- `src/main/resources/db/migration/V7__create_review_tables.sql` — Flyway migration creating `reviews` table with unique constraint on `reservation_id` and indexes on `(doctor_id, rating, created_at DESC)` and `(clinic_id, rating, created_at DESC)`.

### Review Feature (`com.elevate.health_care.features.review`)
- `entity/Review.java` — `@Entity @Table(name = "reviews") extends BaseEntity` aggregate root.
- `dto/CreateReviewRequest.java`, `dto/ReviewResponse.java`, `dto/ReviewSummaryResponse.java` — API request and response records.
- `mapper/ReviewMapper.java` — MapStruct mapper.
- `repository/ReviewRepository.java` — Spring Data JPA repository for doctor, clinic, patient reviews and uniqueness checks.
- `service/ReviewService.java`, `service/ReviewServiceImpl.java` — completed appointment validation, average rating aggregation, anonymous masking, and ownership-protected deletion.
- `controller/PatientReviewController.java` — patient review submission, listing, and deletion.
- `controller/PublicReviewController.java` — public review query endpoints for doctors and clinics.

### Security
- `common/config/SecurityConfig.java` — permitted public `GET` access on `/v1/reviews/**`.

### Tests
- `src/test/java/com/elevate/health_care/features/review/service/ReviewServiceImplTest.java` — unit tests for verified appointment submission, duplicate rejection, and average score calculation.
- `src/test/java/com/elevate/health_care/features/review/controller/PatientReviewControllerTest.java` — MockMvc tests for patient review controller.
- `src/test/java/com/elevate/health_care/features/review/controller/PublicReviewControllerTest.java` — MockMvc tests for public review endpoints.

### Documentation
- `docs/02-database-schema.md` — documented `reviews` table and V7 migration.
- `docs/03-api-reference.md` — documented Review endpoints for patients and public.
- `docs/04-security.md` — documented review authorization rules.
- `docs/walkthroughs/2026-08-15_reviews-and-ratings.md` — this walkthrough.
- `docs/walkthroughs/README.md` — updated index.

## API changes

| Method | Effective Path | Role | Description |
|---|---|---|---|
| POST | `/api/v1/patients/me/reviews` | `PATIENT` | Submit review for a completed appointment |
| GET | `/api/v1/patients/me/reviews` | `PATIENT` | List my submitted reviews |
| DELETE | `/api/v1/patients/me/reviews/{id}` | `PATIENT` | Delete my submitted review |
| GET | `/api/v1/reviews/doctors/{doctorId}` | Public | Get doctor reviews and rating summary |
| GET | `/api/v1/reviews/clinics/{clinicId}` | Public | Get clinic reviews and rating summary |

Updated `docs/03-api-reference.md`: Yes.

## Schema changes
- `V7__create_review_tables.sql`: Additive migration creating `reviews` table and indexes.

## Security impact
- Strict appointment verification: patients can only review appointments that are in `COMPLETED` status and belong to them.
- Anonymity protection: reviews flagged `isAnonymous=true` mask patient name in public responses.

## Configuration
None.

## Known limitations or follow-up tasks
- Phase 7: Platform-wide Admin dashboard views and clinic moderation.
