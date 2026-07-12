-- Crash-recovery leases: allow reclaiming PROCESSING rows after worker crash.
ALTER TABLE notification_outbox
  ADD COLUMN claimed_at TIMESTAMPTZ NULL,
  ADD COLUMN claim_owner VARCHAR(128) NULL;

CREATE INDEX idx_notification_outbox_lease
  ON notification_outbox (status, claimed_at)
  WHERE status = 'PROCESSING';
