-- Client booking-create idempotency: one result per (user, operation, key).
CREATE TABLE booking_idempotency (
    id                  UUID PRIMARY KEY,
    user_id             UUID         NOT NULL,
    operation           VARCHAR(64)  NOT NULL,
    idempotency_key     VARCHAR(100) NOT NULL,
    entity_type         VARCHAR(32)  NOT NULL,
    booking_id          UUID         NOT NULL,
    request_fingerprint VARCHAR(64)  NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_booking_idempotency_user_op_key
        UNIQUE (user_id, operation, idempotency_key)
);

CREATE INDEX idx_booking_idempotency_booking
    ON booking_idempotency (booking_id);
