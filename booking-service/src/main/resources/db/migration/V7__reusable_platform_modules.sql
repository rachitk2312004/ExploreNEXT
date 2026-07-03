-- Reusable platform modules shared by all verticals (hotel, hostel, house, taxi, bus, bike, car):
-- moderation audit, featured listings, verification documents, enhanced reviews, refunds.

-- ── Moderation history ──────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS moderation_history (
    id UUID PRIMARY KEY,
    entity_type VARCHAR(16) NOT NULL,
    entity_id UUID NOT NULL,
    previous_status VARCHAR(32),
    new_status VARCHAR(32),
    action VARCHAR(16) NOT NULL,
    performed_by UUID,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_moderation_entity ON moderation_history(entity_type, entity_id, created_at);

-- ── Featured listings ───────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS featured_listings (
    id UUID PRIMARY KEY,
    entity_type VARCHAR(16) NOT NULL,
    entity_id UUID NOT NULL,
    featured BOOLEAN NOT NULL DEFAULT TRUE,
    featured_until TIMESTAMPTZ,
    priority INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_featured_entity UNIQUE (entity_type, entity_id)
);
CREATE INDEX IF NOT EXISTS idx_featured_active ON featured_listings(entity_type, featured);

-- ── Verification documents ──────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS verification_documents (
    id UUID PRIMARY KEY,
    entity_type VARCHAR(16) NOT NULL,
    entity_id UUID NOT NULL,
    category VARCHAR(32) NOT NULL,
    file_url TEXT NOT NULL,
    public_id VARCHAR(255),
    file_name VARCHAR(255),
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    admin_note TEXT,
    uploaded_by UUID,
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_verif_docs_entity ON verification_documents(entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_verif_docs_status ON verification_documents(status);

-- ── Enhanced reviews: multi-criteria sub-ratings + photos + reply timestamp ──
ALTER TABLE property_reviews ADD COLUMN IF NOT EXISTS cleanliness INTEGER;
ALTER TABLE property_reviews ADD COLUMN IF NOT EXISTS location INTEGER;
ALTER TABLE property_reviews ADD COLUMN IF NOT EXISTS staff INTEGER;
ALTER TABLE property_reviews ADD COLUMN IF NOT EXISTS facilities INTEGER;
ALTER TABLE property_reviews ADD COLUMN IF NOT EXISTS value INTEGER;
ALTER TABLE property_reviews ADD COLUMN IF NOT EXISTS photos TEXT;
ALTER TABLE property_reviews ADD COLUMN IF NOT EXISTS partner_replied_at TIMESTAMPTZ;

-- ── Platform refunds (distinct from the legacy payment-level `refunds` table) ─
CREATE TABLE IF NOT EXISTS platform_refunds (
    id UUID PRIMARY KEY,
    entity_type VARCHAR(16) NOT NULL,
    booking_id UUID NOT NULL,
    user_id UUID NOT NULL,
    partner_id UUID,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    paid_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    requested_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    approved_amount NUMERIC(14,2),
    type VARCHAR(16) NOT NULL DEFAULT 'FULL',
    status VARCHAR(16) NOT NULL DEFAULT 'REQUESTED',
    reason TEXT,
    policy_note TEXT,
    admin_note TEXT,
    requested_by UUID,
    processed_by UUID,
    processed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_platform_refunds_user ON platform_refunds(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_platform_refunds_status ON platform_refunds(status, created_at);
CREATE INDEX IF NOT EXISTS idx_platform_refunds_booking ON platform_refunds(entity_type, booking_id);
