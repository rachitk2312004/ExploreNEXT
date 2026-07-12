-- Cancellation/refund lifecycle hardening: audit fields, idempotency, provider tracking.
ALTER TABLE platform_refunds
    ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(128),
    ADD COLUMN IF NOT EXISTS failure_reason VARCHAR(512),
    ADD COLUMN IF NOT EXISTS provider_status VARCHAR(32),
    ADD COLUMN IF NOT EXISTS ledger_applied BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS policy_snapshot_json TEXT,
    ADD COLUMN IF NOT EXISTS auto_disbursed BOOLEAN NOT NULL DEFAULT FALSE;

-- Expand status column for new refund lifecycle states.
ALTER TABLE platform_refunds
    ALTER COLUMN status TYPE VARCHAR(32);

CREATE UNIQUE INDEX IF NOT EXISTS uq_platform_refunds_idempotency
    ON platform_refunds (idempotency_key)
    WHERE idempotency_key IS NOT NULL AND deleted = FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_platform_refunds_provider_refund
    ON platform_refunds (provider_refund_id)
    WHERE provider_refund_id IS NOT NULL AND deleted = FALSE;

-- Track applied provider refunds to prevent webhook/API double-apply.
CREATE TABLE IF NOT EXISTS finance_refund_applications (
    id UUID PRIMARY KEY,
    finance_payment_id UUID NOT NULL REFERENCES finance_payments(id),
    provider_refund_id VARCHAR(255) NOT NULL,
    amount NUMERIC(14,2) NOT NULL,
    source VARCHAR(32) NOT NULL,
    platform_refund_id UUID,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_finance_refund_applications_provider UNIQUE (provider_refund_id)
);

CREATE INDEX IF NOT EXISTS idx_finance_refund_applications_payment
    ON finance_refund_applications (finance_payment_id);
