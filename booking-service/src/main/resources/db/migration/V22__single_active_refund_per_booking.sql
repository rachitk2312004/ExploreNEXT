-- Prevent a second non-REJECTED platform refund row for the same booking.
-- Cancellation FAILED/MANUAL_REVIEW/PROCESSING must block guest/admin dual disbursement.
CREATE UNIQUE INDEX IF NOT EXISTS uq_platform_refunds_one_active_per_booking
    ON platform_refunds (entity_type, booking_id)
    WHERE deleted = FALSE AND status <> 'REJECTED';
