-- Link refresh tokens to access sessions for logout revocation.
ALTER TABLE refresh_tokens
    ADD COLUMN IF NOT EXISTS session_id VARCHAR(64);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_session_id
    ON refresh_tokens (session_id)
    WHERE session_id IS NOT NULL AND revoked = false;
