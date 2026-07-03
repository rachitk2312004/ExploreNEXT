-- Partner onboarding foundation: extended business fields, terms/submission tracking,
-- and an audit trail of status transitions (doubles as the approval-notes store).

-- Extended business profile fields captured during the onboarding wizard
ALTER TABLE partners ADD COLUMN IF NOT EXISTS pan_number VARCHAR(50);
ALTER TABLE partners ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE partners ADD COLUMN IF NOT EXISTS website VARCHAR(512);
ALTER TABLE partners ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION;
ALTER TABLE partners ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION;
ALTER TABLE partners ADD COLUMN IF NOT EXISTS maps_link VARCHAR(1024);
ALTER TABLE partners ADD COLUMN IF NOT EXISTS terms_accepted_at TIMESTAMPTZ;
ALTER TABLE partners ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMPTZ;

-- Status transition audit trail + approval notes
CREATE TABLE IF NOT EXISTS partner_status_history (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    from_status VARCHAR(20),
    to_status VARCHAR(20) NOT NULL,
    note TEXT,
    changed_by UUID,
    actor_role VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_partner_status_history_partner
    ON partner_status_history(partner_id, created_at DESC);
