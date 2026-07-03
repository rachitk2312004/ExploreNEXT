-- Phase 2 Increment 1: Hotel vertical
-- Extra hotel/room columns, hotel bookings ledger, coupons, partner auto-confirm.

-- ── Hotel: additional detail columns ───────────────────────────────────────
ALTER TABLE hotels ADD COLUMN IF NOT EXISTS gst_number VARCHAR(40);
ALTER TABLE hotels ADD COLUMN IF NOT EXISTS pan_number VARCHAR(20);
ALTER TABLE hotels ADD COLUMN IF NOT EXISTS property_rules TEXT;
ALTER TABLE hotels ADD COLUMN IF NOT EXISTS cover_image_url TEXT;
ALTER TABLE hotels ADD COLUMN IF NOT EXISTS moderation_note TEXT;

-- ── Hotel rooms: additional detail / pricing columns ───────────────────────
ALTER TABLE hotel_rooms ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE hotel_rooms ADD COLUMN IF NOT EXISTS beds INTEGER NOT NULL DEFAULT 1;
ALTER TABLE hotel_rooms ADD COLUMN IF NOT EXISTS bathrooms INTEGER NOT NULL DEFAULT 1;
ALTER TABLE hotel_rooms ADD COLUMN IF NOT EXISTS area_sqft INTEGER;
ALTER TABLE hotel_rooms ADD COLUMN IF NOT EXISTS smoking_allowed BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE hotel_rooms ADD COLUMN IF NOT EXISTS currency VARCHAR(8) NOT NULL DEFAULT 'INR';
ALTER TABLE hotel_rooms ADD COLUMN IF NOT EXISTS extra_guest_price NUMERIC(14,2);
ALTER TABLE hotel_rooms ADD COLUMN IF NOT EXISTS security_deposit NUMERIC(14,2);
ALTER TABLE hotel_rooms ADD COLUMN IF NOT EXISTS visible BOOLEAN NOT NULL DEFAULT TRUE;

-- ── Partner settings: auto-confirm toggle ──────────────────────────────────
ALTER TABLE partner_settings ADD COLUMN IF NOT EXISTS auto_confirm_bookings BOOLEAN NOT NULL DEFAULT TRUE;

-- ── Coupons (used by the pricing engine) ───────────────────────────────────
CREATE TABLE IF NOT EXISTS coupons (
    id UUID PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    description VARCHAR(255),
    percent_off NUMERIC(5,2),
    flat_off NUMERIC(14,2),
    max_discount NUMERIC(14,2),
    min_subtotal NUMERIC(14,2),
    valid_from DATE,
    valid_until DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_coupons_code UNIQUE (code)
);

-- ── Hotel bookings ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS hotel_bookings (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    hotel_id UUID NOT NULL REFERENCES hotels(id) ON DELETE CASCADE,
    room_id UUID NOT NULL REFERENCES hotel_rooms(id) ON DELETE CASCADE,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    check_in DATE NOT NULL,
    check_out DATE NOT NULL,
    nights INTEGER NOT NULL,
    rooms_count INTEGER NOT NULL DEFAULT 1,
    guest_count INTEGER NOT NULL DEFAULT 1,
    extra_beds INTEGER NOT NULL DEFAULT 0,
    guest_name VARCHAR(255),
    guest_email VARCHAR(255),
    notes TEXT,
    coupon_code VARCHAR(64),
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    room_subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
    discount_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    coupon_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    extra_guest_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    extra_bed_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    cleaning_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    service_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    platform_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    security_deposit NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    confirmed_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    cancellation_reason VARCHAR(1000),
    checked_in_at TIMESTAMPTZ,
    checked_out_at TIMESTAMPTZ,
    hold_expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_hotel_bookings_user ON hotel_bookings(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_hotel_bookings_hotel ON hotel_bookings(hotel_id, created_at);
CREATE INDEX IF NOT EXISTS idx_hotel_bookings_partner ON hotel_bookings(partner_id, created_at);
CREATE INDEX IF NOT EXISTS idx_hotel_bookings_room_dates ON hotel_bookings(room_id, check_in, check_out);
