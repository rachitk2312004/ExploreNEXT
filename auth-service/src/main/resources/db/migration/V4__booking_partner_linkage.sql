-- Phase 1: bookingPartnerId linkage
-- Stores the booking-service Partner UUID on the user row so the JWT can carry
-- it without a cross-service call on every token issuance.
-- booking_partner_status is a denormalised copy kept in sync by the internal API
-- (activate → APPROVED, deactivate → SUSPENDED) so callers can make routing
-- decisions from the token alone without a round-trip.

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS booking_partner_id     UUID,
    ADD COLUMN IF NOT EXISTS booking_partner_status VARCHAR(20);

CREATE INDEX IF NOT EXISTS idx_users_booking_partner_id
    ON users (booking_partner_id)
    WHERE deleted = FALSE;
