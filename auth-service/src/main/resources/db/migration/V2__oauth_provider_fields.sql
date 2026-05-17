-- OAuth provider fields and nullable credentials for social sign-up

ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;
ALTER TABLE users ALTER COLUMN phone_number DROP NOT NULL;

ALTER TABLE users ADD COLUMN IF NOT EXISTS auth_provider VARCHAR(20) NOT NULL DEFAULT 'LOCAL';
ALTER TABLE users ADD COLUMN IF NOT EXISTS provider_id VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS profile_image_url TEXT;

-- Drop table-level unique on phone if present, use partial unique index
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_phone_number_key;

CREATE UNIQUE INDEX IF NOT EXISTS idx_users_provider_id
    ON users (auth_provider, provider_id)
    WHERE provider_id IS NOT NULL AND deleted = FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS idx_users_phone_active
    ON users (phone_number)
    WHERE phone_number IS NOT NULL AND deleted = FALSE;

UPDATE users SET auth_provider = 'LOCAL' WHERE auth_provider IS NULL;
