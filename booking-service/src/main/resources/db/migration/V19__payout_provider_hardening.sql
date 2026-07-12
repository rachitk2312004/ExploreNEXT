-- Payout rail metadata + server-side idempotency for partner withdrawals.
ALTER TABLE finance_payout_requests
    ADD COLUMN IF NOT EXISTS provider VARCHAR(32),
    ADD COLUMN IF NOT EXISTS provider_payout_id VARCHAR(128),
    ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(64);

CREATE UNIQUE INDEX IF NOT EXISTS uq_finance_payout_idempotency_key
    ON finance_payout_requests (idempotency_key)
    WHERE idempotency_key IS NOT NULL AND deleted = FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_finance_payout_provider_payout_id
    ON finance_payout_requests (provider, provider_payout_id)
    WHERE provider_payout_id IS NOT NULL AND deleted = FALSE;
