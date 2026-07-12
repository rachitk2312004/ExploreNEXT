# Notification architecture (Wave 5–6)

## Ownership

| Path | Service | Port |
|------|---------|------|
| `/api/v1/notifications/**` | notification-service | 8085 |
| `/api/v1/devices/**` | notification-service | 8085 |
| `/api/v1/social/notifications/**` | social-service (legacy Mongo **read** + WebSocket) | 8084 |
| `/internal/v1/notifications/**` | notification-service (service-key only) | 8085 |

Auth email (verify / password reset) stays in auth-service and is not user-disableable.

## Source of truth

**notification-service** is the unified durable inbox. Producers no longer dual-write a second persistent inbox for new events:

| Producer | Durable path | Compatibility storage |
|----------|--------------|------------------------|
| booking | Outbox → notification-service | Local `notifications` table is **historical read-only** (no new writes) |
| social | Outbox → notification-service + WebSocket toast | Mongo `notifications` is **legacy read-only** for old rows |
| auth / trip | Outbox → notification-service | None |

## Transactional outbox (Wave 6–7)

No Kafka/RabbitMQ. Each producer DB has `notification_outbox`:

1. Business transaction writes a `PENDING` outbox row (same TX as the domain change when possible).
2. Scheduled relay claims `PENDING`/`FAILED` rows (or expired `PROCESSING` leases) → `PROCESSING` with `claimed_at` / `claim_owner`.
3. Sync HTTP `POST /internal/v1/notifications` with the existing idempotency key.
4. Success → `SENT`; failure → `FAILED` + exponential backoff (`2^attempts` seconds, cap 300s, max 8 attempts).
5. Crash recovery: `PROCESSING` rows with `claimed_at` older than `app.notification-outbox.lease-seconds` (default 60) are reclaimable; active leases are not.
6. Daily cleanup deletes `SENT` rows older than retention (default 7 days).

Business requests never fail because notification-service or Expo is down.

## Preferences

- **User prefs** (notification-service): booking updates, trip reminders, social activity, promotions, push, product email.
- **Partner prefs** (booking `PartnerSettings`): `notifyBookings`, `notifyReviews`, `notifyPayouts` gate partner-facing optional events. `PARTNER_*` lifecycle always notifies.

## Trip reminders

Owner always notified. Members notified only when `trip_members.linked_user_id` is set (optional account link). No invented user IDs.
