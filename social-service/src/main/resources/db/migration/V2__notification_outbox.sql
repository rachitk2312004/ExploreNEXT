CREATE TABLE notification_outbox (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    category VARCHAR(32) NOT NULL,
    notification_type VARCHAR(64) NOT NULL,
    title VARCHAR(255) NOT NULL,
    body TEXT,
    reference_id VARCHAR(128),
    deep_link VARCHAR(512),
    idempotency_key VARCHAR(255) NOT NULL,
    source_service VARCHAR(64) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_error TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    sent_at TIMESTAMPTZ,
    CONSTRAINT uq_notification_outbox_idempotency UNIQUE (idempotency_key)
);

CREATE INDEX idx_notification_outbox_poll ON notification_outbox (status, next_attempt_at);
