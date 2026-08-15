# 2026-08-15 — In-App Notifications & Domain Events

## Summary
Implemented Phase 5 of the platform scope: introduced the `features/notification/` vertical slice with `Notification` aggregate root (recipient, title, message, type, reference entity id, unread status, timestamps). Added `V6__create_notification_tables.sql` Flyway migration creating `notifications` table and index on `(recipient_id, is_read, created_at DESC)`. Implemented `NotificationService`, `AppointmentDomainEvent` and `ReservationNotificationListener` for asynchronous event decoupled alerts (booking, confirmation, cancellation, completion), and `NotificationController` with authentication security.

## Files changed

### Database & Migrations
- `src/main/resources/db/migration/V6__create_notification_tables.sql` — Flyway migration creating `notifications` table with FK to `users(id)` and composite index on `(recipient_id, is_read, created_at DESC)`.

### Notification Feature (`com.elevate.health_care.features.notification`)
- `entity/NotificationType.java` — enum (`APPOINTMENT_BOOKED`, `APPOINTMENT_CONFIRMED`, `APPOINTMENT_CANCELLED`, `APPOINTMENT_COMPLETED`, `CLINIC_INVITATION`, `GENERAL`).
- `entity/Notification.java` — `@Entity @Table(name = "notifications") extends BaseEntity` aggregate root.
- `dto/NotificationResponse.java`, `dto/UnreadCountResponse.java` — API response records.
- `mapper/NotificationMapper.java` — MapStruct mapper.
- `repository/NotificationRepository.java` — Spring Data JPA repository for recipient notifications and unread counts.
- `event/AppointmentDomainEvent.java` — decoupled appointment lifecycle domain event.
- `listener/ReservationNotificationListener.java` — event listener translating appointment lifecycle events into recipient in-app notifications.
- `service/NotificationService.java`, `service/NotificationServiceImpl.java` — notification dispatch, unread counting, single and bulk read operations.
- `controller/NotificationController.java` — REST controller for `/v1/notifications`.

### Reservation Feature Integration
- `features/reservation/service/ReservationServiceImpl.java` — injected `ApplicationEventPublisher` to emit `AppointmentDomainEvent` upon appointment booking, cancellation, and status updates.

### Tests
- `src/test/java/com/elevate/health_care/features/notification/service/NotificationServiceImplTest.java` — unit tests for notification creation, filtering, unread counting, and mark-all-as-read.
- `src/test/java/com/elevate/health_care/features/notification/listener/ReservationNotificationListenerTest.java` — unit tests for domain event handling.
- `src/test/java/com/elevate/health_care/features/notification/controller/NotificationControllerTest.java` — MockMvc controller test suite.
- `src/test/java/com/elevate/health_care/features/reservation/service/ReservationServiceImplTest.java` — updated with `ApplicationEventPublisher` mock.

### Documentation
- `docs/02-database-schema.md` — documented `notifications` table and V6 migration.
- `docs/03-api-reference.md` — documented Notification endpoints.
- `docs/04-security.md` — documented notification authorization rules.
- `docs/walkthroughs/2026-08-15_notifications-and-events.md` — this walkthrough.
- `docs/walkthroughs/README.md` — updated index.

## API changes

| Method | Effective Path | Role | Description |
|---|---|---|---|
| GET | `/api/v1/notifications` | Authenticated | List recipient's notifications (optional `unreadOnly`) |
| GET | `/api/v1/notifications/unread-count` | Authenticated | Get total count of unread notifications |
| PATCH | `/api/v1/notifications/{id}/read` | Authenticated | Mark a single notification as read |
| PATCH | `/api/v1/notifications/read-all` | Authenticated | Mark all recipient's unread notifications as read |

Updated `docs/03-api-reference.md`: Yes.

## Schema changes
- `V6__create_notification_tables.sql`: Additive migration creating `notifications` table and index on `(recipient_id, is_read, created_at DESC)`.

## Security impact
- Strict recipient ownership verification: users can only view, read, or mark as read notifications belonging to their authenticated user ID.

## Configuration
None.

## Known limitations or follow-up tasks
- Phase 6: Reviews & Ratings for completed appointments.
