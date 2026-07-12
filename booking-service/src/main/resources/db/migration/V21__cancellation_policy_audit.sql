-- Audit actor/policy type for cancellation refunds (historical snapshots already on policy_snapshot_json).
ALTER TABLE platform_refunds
    ADD COLUMN IF NOT EXISTS cancellation_actor VARCHAR(16),
    ADD COLUMN IF NOT EXISTS policy_type VARCHAR(32);

CREATE INDEX IF NOT EXISTS idx_platform_refunds_policy_type
    ON platform_refunds (policy_type);
