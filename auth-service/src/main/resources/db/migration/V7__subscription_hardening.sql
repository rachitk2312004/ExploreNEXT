-- Subscription hardening: webhook processing states, provider sync metadata

ALTER TABLE subscriptions
    ADD COLUMN IF NOT EXISTS provider_status VARCHAR(32),
    ADD COLUMN IF NOT EXISTS last_synced_period_end TIMESTAMPTZ;

ALTER TABLE subscription_webhook_events
    ADD COLUMN IF NOT EXISTS processing_state VARCHAR(32);

UPDATE subscription_webhook_events
SET processing_state = CASE
    WHEN processed = TRUE THEN 'PROCESSED'
    WHEN processing_error IS NOT NULL THEN 'FAILED'
    ELSE 'RECEIVED'
END
WHERE processing_state IS NULL;

ALTER TABLE subscription_webhook_events
    ALTER COLUMN processing_state SET NOT NULL,
    ALTER COLUMN processing_state SET DEFAULT 'RECEIVED';

CREATE INDEX IF NOT EXISTS idx_sub_webhook_events_state
    ON subscription_webhook_events(processing_state)
    WHERE deleted = FALSE;
