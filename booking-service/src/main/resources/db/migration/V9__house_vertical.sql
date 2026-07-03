-- Phase 4: Local House / Homestay vertical.
-- Extends the V5 houses + house_calendar tables with the fields needed for a
-- complete whole-property booking system and adds the house_bookings table.
-- Reuses shared platform tables for moderation, documents, featured listings,
-- reviews, refunds, seasonal_pricing, and property_images.

-- ============================ HOUSES ============================
ALTER TABLE houses ADD COLUMN IF NOT EXISTS beds INTEGER NOT NULL DEFAULT 1;
ALTER TABLE houses ADD COLUMN IF NOT EXISTS base_guests INTEGER NOT NULL DEFAULT 1;
ALTER TABLE houses ADD COLUMN IF NOT EXISTS amenities TEXT;
ALTER TABLE houses ADD COLUMN IF NOT EXISTS contact_number VARCHAR(40);
ALTER TABLE houses ADD COLUMN IF NOT EXISTS contact_email VARCHAR(255);
ALTER TABLE houses ADD COLUMN IF NOT EXISTS check_in_time VARCHAR(40);
ALTER TABLE houses ADD COLUMN IF NOT EXISTS check_out_time VARCHAR(40);
ALTER TABLE houses ADD COLUMN IF NOT EXISTS cancellation_policy TEXT;
ALTER TABLE houses ADD COLUMN IF NOT EXISTS seasonal_price NUMERIC(14,2);
ALTER TABLE houses ADD COLUMN IF NOT EXISTS discount_percent NUMERIC(5,2) NOT NULL DEFAULT 0;
ALTER TABLE houses ADD COLUMN IF NOT EXISTS currency VARCHAR(8) NOT NULL DEFAULT 'INR';
ALTER TABLE houses ADD COLUMN IF NOT EXISTS instant_book BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE houses ADD COLUMN IF NOT EXISTS cover_image_url TEXT;
ALTER TABLE houses ADD COLUMN IF NOT EXISTS moderation_note TEXT;

-- Migrate legacy property-type default to the new canonical value
UPDATE houses SET house_type = 'ENTIRE_HOUSE' WHERE house_type = 'ENTIRE_HOME';

-- ============================ HOUSE CALENDAR ============================
ALTER TABLE house_calendar ADD COLUMN IF NOT EXISTS maintenance BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE house_calendar ADD COLUMN IF NOT EXISTS block_reason VARCHAR(255);

-- ============================ HOUSE BOOKINGS ============================
CREATE TABLE IF NOT EXISTS house_bookings (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    house_id UUID NOT NULL REFERENCES houses(id) ON DELETE CASCADE,
    partner_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    check_in DATE NOT NULL,
    check_out DATE NOT NULL,
    nights INTEGER NOT NULL,
    guest_count INTEGER NOT NULL DEFAULT 1,
    guest_name VARCHAR(255),
    guest_email VARCHAR(255),
    notes TEXT,
    coupon_code VARCHAR(64),
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    room_subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
    discount_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    coupon_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    extra_guest_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    cleaning_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    service_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    platform_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    security_deposit NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    confirmed_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    cancellation_reason VARCHAR(512),
    checked_in_at TIMESTAMPTZ,
    checked_out_at TIMESTAMPTZ,
    hold_expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_house_bookings_user ON house_bookings(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_house_bookings_house ON house_bookings(house_id, created_at);
CREATE INDEX IF NOT EXISTS idx_house_bookings_partner ON house_bookings(partner_id, created_at);
CREATE INDEX IF NOT EXISTS idx_house_bookings_house_dates ON house_bookings(house_id, check_in, check_out);

-- House-specific amenity catalog additions (idempotent)
INSERT INTO amenities (id, amenity_key, label, category, icon, active, created_at, updated_at, deleted)
VALUES
    (gen_random_uuid(), 'KITCHEN', 'Kitchen', 'PROPERTY', 'utensils', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'WASHING_MACHINE', 'Washing Machine', 'PROPERTY', 'washing-machine', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'PRIVATE_POOL', 'Private Pool', 'PROPERTY', 'waves', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'GARDEN', 'Garden', 'PROPERTY', 'trees', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'BBQ', 'BBQ / Grill', 'PROPERTY', 'flame', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'FIREPLACE', 'Fireplace', 'PROPERTY', 'flame', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'BALCONY', 'Balcony / Terrace', 'PROPERTY', 'building', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'WORKSPACE', 'Dedicated Workspace', 'PROPERTY', 'laptop', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'SELF_CHECKIN', 'Self Check-in', 'PROPERTY', 'key', TRUE, now(), now(), FALSE)
ON CONFLICT (amenity_key) DO NOTHING;
