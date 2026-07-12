-- Premium subscription billing (Razorpay recurring)

ALTER TABLE subscriptions
    ADD COLUMN IF NOT EXISTS status VARCHAR(32) NOT NULL DEFAULT 'FREE',
    ADD COLUMN IF NOT EXISTS razorpay_plan_id VARCHAR(64),
    ADD COLUMN IF NOT EXISTS current_period_start TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS current_period_end TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS cancel_at_period_end BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS last_razorpay_payment_id VARCHAR(64),
    ADD COLUMN IF NOT EXISTS pending_checkout_subscription_id VARCHAR(64);

CREATE INDEX IF NOT EXISTS idx_subscriptions_external_sub ON subscriptions(external_subscription_id)
    WHERE external_subscription_id IS NOT NULL;

CREATE TABLE IF NOT EXISTS subscription_webhook_events (
    id UUID PRIMARY KEY,
    event_id VARCHAR(128) NOT NULL UNIQUE,
    event_type VARCHAR(128) NOT NULL,
    razorpay_subscription_id VARCHAR(64),
    user_id UUID REFERENCES users(id),
    payload TEXT NOT NULL,
    signature_verified BOOLEAN NOT NULL DEFAULT FALSE,
    processed BOOLEAN NOT NULL DEFAULT FALSE,
    processing_error VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_sub_webhook_events_sub ON subscription_webhook_events(razorpay_subscription_id);
