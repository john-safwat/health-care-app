# 2026-08-15 — Fix: HTML emails were silently failing to send (Thymeleaf fragment composition)

## Date

2026-08-15

## Summary

Every HTML email introduced in [2026-08-15_forgot-password-verify-token-and-html-emails.md](2026-08-15_forgot-password-verify-token-and-html-emails.md) (`welcome`, `otp-code`, `login-alert`, `password-reset-success`) was failing to render since the moment that feature shipped. `email/fragments/layout.html` inserts its body via `th:insert="${content}"`, expecting a Thymeleaf `content` variable holding a fragment reference, but nothing ever supplied one: the four child templates selected the layout with a bare `th:replace="~{email/fragments/layout :: html}"` (no argument), and `EmailMessageSender` never set a `content` context variable either. Every render threw `org.thymeleaf.exceptions.TemplateInputException: Error resolving fragment: "${content}"`, which `EmailMessageSender.send()`'s catch-all silently swallowed and logged as `ERROR` — so the app looked healthy while zero HTML emails (welcome, login alert, OTP code, password-reset confirmation) were ever actually delivered. Found via a production `ERROR` log entry for `email/login-alert` at login time.

Fixed using Thymeleaf's built-in parameterized-fragment pattern (no new dependency): `layout.html`'s `<html>` tag is now declared as `th:fragment="layout(content)"`, and each child template passes its own `content` div in as the fragment argument (`th:replace="~{email/fragments/layout :: layout(~{::content})}"`). No Java changes were needed.

## Files changed

**`features/notification` (templates only, no Java changes in this feature):**
- `src/main/resources/templates/email/fragments/layout.html` — `<html>` root now declares `th:fragment="layout(content)"` instead of being selected as a bare `:: html` tag.
- `src/main/resources/templates/email/welcome.html`, `otp-code.html`, `login-alert.html`, `password-reset-success.html` — root `th:replace` changed from `~{email/fragments/layout :: html}` to `~{email/fragments/layout :: layout(~{::content})}`, passing each template's own `th:fragment="content"` div as the layout's `content` argument.

**Tests:**
- `src/test/java/com/elevate/health_care/features/notification/messaging/EmailTemplateRenderingTest.java` (new) — renders all 4 templates (+ one Arabic/RTL case) through the same auto-configured `ITemplateEngine` Spring Boot wires in production (via `ApplicationContextRunner` + `ThymeleafAutoConfiguration`/`MessageSourceAutoConfiguration`, no DB required). This is a real-rendering regression guard: the existing `EmailMessageSenderTest` mocks `ITemplateEngine` entirely, which is why it never caught this bug. Verified the new test fails with the exact production `TemplateInputException` against the pre-fix templates, and passes against the fix.

## API changes

None. No endpoint, request, or response shape changed.

## Schema changes

None.

## Security impact

None directly, but this closes a functional gap in the auth security posture documented in [04-security.md](../04-security.md): login-alert and password-reset-success are user-facing security notifications, and neither was actually reaching users before this fix (both failed silently). No new roles, permissions, or PHI-adjacent fields.

## Configuration

None. No new `application.yml` keys or environment variables.

## Known limitations / follow-up

- `EmailMessageSender.send()` still swallows all rendering/send exceptions by design (channel-failure isolation, per its own comment) and only surfaces them as `ERROR` logs — this class of bug (template composition broken, but the app "looks" fine) can recur silently for any *future* email template unless it's covered by a real-rendering test like the one added here. Consider extending `EmailTemplateRenderingTest` whenever a new email template is introduced, rather than relying solely on mocked `ITemplateEngine` tests.
