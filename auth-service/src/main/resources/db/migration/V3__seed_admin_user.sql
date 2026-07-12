-- AUTH-02: insecure default admin credentials are no longer seeded by Flyway.
-- Create the initial admin via ADMIN_BOOTSTRAP_ENABLED / ADMIN_BOOTSTRAP_EMAIL /
-- ADMIN_BOOTSTRAP_PASSWORD (see AdminBootstrapRunner) after deploy.
--
-- Environments that previously applied the old V3 seed should also run V8, which
-- deactivates the known admin@123 account. If Flyway checksum validation fails
-- after this change, run: flyway repair (checksum update only).

SELECT 1;
