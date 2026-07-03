-- Phase 3: Hostel vertical.
-- Extends the V5 hostel tables with policies, pricing, amenities, visibility,
-- and adds the hostel_bookings table. Reuses shared platform tables for
-- moderation, documents, featured listings, reviews, refunds, and images.

-- ============================ HOSTELS ============================
ALTER TABLE hostels ADD COLUMN IF NOT EXISTS check_in_time VARCHAR(20);
ALTER TABLE hostels ADD COLUMN IF NOT EXISTS check_out_time VARCHAR(20);
ALTER TABLE hostels ADD COLUMN IF NOT EXISTS cancellation_policy TEXT;
ALTER TABLE hostels ADD COLUMN IF NOT EXISTS house_rules TEXT;
ALTER TABLE hostels ADD COLUMN IF NOT EXISTS cover_image_url TEXT;
ALTER TABLE hostels ADD COLUMN IF NOT EXISTS moderation_note TEXT;

-- ============================ DORMS ============================
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS weekend_price NUMERIC(14,2);
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS seasonal_price NUMERIC(14,2);
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS discount_percent NUMERIC(5,2) NOT NULL DEFAULT 0;
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS currency VARCHAR(8) NOT NULL DEFAULT 'INR';
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS min_stay_nights INTEGER NOT NULL DEFAULT 1;
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS max_stay_nights INTEGER;
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS amenities TEXT;
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE hostel_dorms ADD COLUMN IF NOT EXISTS visible BOOLEAN NOT NULL DEFAULT TRUE;

-- ============================ BEDS ============================
ALTER TABLE hostel_beds ADD COLUMN IF NOT EXISTS price NUMERIC(14,2);

-- ============================ PRIVATE ROOMS ============================
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS room_type VARCHAR(20) NOT NULL DEFAULT 'DOUBLE';
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS weekend_price NUMERIC(14,2);
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS seasonal_price NUMERIC(14,2);
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS discount_percent NUMERIC(5,2) NOT NULL DEFAULT 0;
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS currency VARCHAR(8) NOT NULL DEFAULT 'INR';
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS min_stay_nights INTEGER NOT NULL DEFAULT 1;
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS max_stay_nights INTEGER;
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS amenities TEXT;
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE hostel_private_rooms ADD COLUMN IF NOT EXISTS visible BOOLEAN NOT NULL DEFAULT TRUE;

-- ============================ HOSTEL BOOKINGS ============================
CREATE TABLE IF NOT EXISTS hostel_bookings (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    hostel_id UUID NOT NULL REFERENCES hostels(id) ON DELETE CASCADE,
    partner_id UUID NOT NULL,
    booking_type VARCHAR(20) NOT NULL,
    dorm_id UUID,
    private_room_id UUID,
    bed_ids TEXT,
    beds_count INTEGER NOT NULL DEFAULT 0,
    rooms_count INTEGER NOT NULL DEFAULT 0,
    guest_gender VARCHAR(10),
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
CREATE INDEX IF NOT EXISTS idx_hostel_bookings_user ON hostel_bookings(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_hostel_bookings_hostel ON hostel_bookings(hostel_id, created_at);
CREATE INDEX IF NOT EXISTS idx_hostel_bookings_partner ON hostel_bookings(partner_id, created_at);
CREATE INDEX IF NOT EXISTS idx_hostel_bookings_room_dates ON hostel_bookings(private_room_id, check_in, check_out);
CREATE INDEX IF NOT EXISTS idx_hostel_bookings_dorm_dates ON hostel_bookings(dorm_id, check_in, check_out);

-- Hostel-specific amenity catalog additions
INSERT INTO amenities (id, amenity_key, label, category, icon, active, created_at, updated_at, deleted)
VALUES
    (gen_random_uuid(), 'BREAKFAST', 'Breakfast', 'PROPERTY', 'coffee', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'LINEN', 'Linen Included', 'PROPERTY', 'bed', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'READING_LIGHT', 'Reading Light', 'ROOM', 'lamp', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'PRIVACY_CURTAIN', 'Privacy Curtain', 'ROOM', 'square', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'POWER_OUTLET', 'Power Outlet', 'ROOM', 'plug', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'LUGGAGE_STORAGE', 'Luggage Storage', 'PROPERTY', 'briefcase', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'TWENTY_FOUR_HR_RECEPTION', '24h Reception', 'PROPERTY', 'clock', TRUE, now(), now(), FALSE)
ON CONFLICT (amenity_key) DO NOTHING;
