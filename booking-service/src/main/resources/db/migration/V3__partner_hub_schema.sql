-- Partner Hub: extended schema for listings, bookings, reviews, earnings, support, place suggestions

-- Listings: house rules
ALTER TABLE inventories ADD COLUMN IF NOT EXISTS rules TEXT;

-- Bookings: check-in / check-out lifecycle
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS checked_in_at TIMESTAMPTZ;
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS checked_out_at TIMESTAMPTZ;

-- Reviews: guest info + partner reply
ALTER TABLE reviews ADD COLUMN IF NOT EXISTS guest_name VARCHAR(255);
ALTER TABLE reviews ADD COLUMN IF NOT EXISTS guest_email VARCHAR(255);
ALTER TABLE reviews ADD COLUMN IF NOT EXISTS partner_reply TEXT;
ALTER TABLE reviews ADD COLUMN IF NOT EXISTS partner_replied_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_reviews_partner_inventory ON reviews(inventory_id, created_at DESC);

-- Partner settings (GST, bank, UPI, notifications, profile image)
CREATE TABLE IF NOT EXISTS partner_settings (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL UNIQUE REFERENCES partners(id) ON DELETE CASCADE,
    gst_number VARCHAR(50),
    bank_account_name VARCHAR(255),
    bank_account_number VARCHAR(50),
    bank_ifsc VARCHAR(20),
    bank_name VARCHAR(255),
    upi_id VARCHAR(100),
    profile_image_url TEXT,
    profile_image_public_id VARCHAR(255),
    notify_bookings BOOLEAN NOT NULL DEFAULT TRUE,
    notify_reviews BOOLEAN NOT NULL DEFAULT TRUE,
    notify_payouts BOOLEAN NOT NULL DEFAULT TRUE,
    notify_marketing BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_partner_settings_partner ON partner_settings(partner_id);

-- Partner earnings ledger (created on booking confirmation)
CREATE TABLE IF NOT EXISTS partner_earnings (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    booking_id UUID NOT NULL REFERENCES bookings(id),
    gross_amount DECIMAL(14,2) NOT NULL,
    platform_fee DECIMAL(14,2) NOT NULL DEFAULT 0,
    net_amount DECIMAL(14,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    payout_id UUID,
    description VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_partner_earnings_partner ON partner_earnings(partner_id);
CREATE INDEX IF NOT EXISTS idx_partner_earnings_status ON partner_earnings(partner_id, status);
CREATE INDEX IF NOT EXISTS idx_partner_earnings_booking ON partner_earnings(booking_id);

-- Payouts to partners
CREATE TABLE IF NOT EXISTS payouts (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    amount DECIMAL(14,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    reference VARCHAR(100),
    processed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_payouts_partner ON payouts(partner_id);
CREATE INDEX IF NOT EXISTS idx_payouts_status ON payouts(partner_id, status);

ALTER TABLE partner_earnings
    ADD CONSTRAINT fk_partner_earnings_payout
    FOREIGN KEY (payout_id) REFERENCES payouts(id);

-- Support tickets
CREATE TABLE IF NOT EXISTS support_tickets (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    subject VARCHAR(255) NOT NULL,
    category VARCHAR(50) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_support_tickets_partner ON support_tickets(partner_id);
CREATE INDEX IF NOT EXISTS idx_support_tickets_status ON support_tickets(partner_id, status);

-- Support ticket messages
CREATE TABLE IF NOT EXISTS support_messages (
    id UUID PRIMARY KEY,
    ticket_id UUID NOT NULL REFERENCES support_tickets(id) ON DELETE CASCADE,
    sender_id UUID NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_support_messages_ticket ON support_messages(ticket_id);

-- Support ticket attachments
CREATE TABLE IF NOT EXISTS support_attachments (
    id UUID PRIMARY KEY,
    ticket_id UUID NOT NULL REFERENCES support_tickets(id) ON DELETE CASCADE,
    message_id UUID REFERENCES support_messages(id) ON DELETE SET NULL,
    file_url TEXT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100),
    public_id VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_support_attachments_ticket ON support_attachments(ticket_id);

-- Place suggestions from partners
CREATE TABLE IF NOT EXISTS place_suggestions (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    address TEXT,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100),
    description TEXT,
    estimated_price DECIMAL(14,2),
    contact_number VARCHAR(20),
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    image_urls TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_place_suggestions_partner ON place_suggestions(partner_id);
CREATE INDEX IF NOT EXISTS idx_place_suggestions_status ON place_suggestions(status);

-- Partner-scoped booking lookup index
CREATE INDEX IF NOT EXISTS idx_booking_items_inventory_partner
    ON booking_items(inventory_id);
