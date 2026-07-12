-- Revoke the historical Flyway-seeded admin account that used a known password.
-- Safe no-op when the user was never created or already rotated.

UPDATE users
SET
    active = FALSE,
    password_hash = '$2b$12$RevokedSeededAdminNoLongerUsablexxxxxxxxxxxxxxxxxxxxxxx',
    updated_at = NOW()
WHERE email = 'admin2312004@explorenext.com'
  AND deleted = FALSE
  AND password_hash = '$2b$12$JstoyEAWLsGutYg2Docm3ONp7kRVz8Lg5OJtyGCZVlhJEElb3Ivge';
