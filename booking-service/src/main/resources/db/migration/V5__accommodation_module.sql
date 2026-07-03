-- Phase 2: Accommodation module (Hotels, Hostels, Local Houses)
-- Normalized schema with FKs, indexes, soft delete, and audit timestamps.

-- ============================ HOTELS ============================
CREATE TABLE IF NOT EXISTS hotels (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    star_rating INTEGER,
    address_line1 VARCHAR(512),
    city VARCHAR(120) NOT NULL,
    state VARCHAR(120),
    country VARCHAR(120) NOT NULL DEFAULT 'India',
    pincode VARCHAR(20),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    maps_link VARCHAR(1024),
    contact_number VARCHAR(40),
    contact_email VARCHAR(255),
    website VARCHAR(512),
    check_in_time VARCHAR(20),
    check_out_time VARCHAR(20),
    cancellation_policy TEXT,
    amenities TEXT,
    languages_spoken VARCHAR(512),
    logo_url TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_hotels_partner ON hotels(partner_id);
CREATE INDEX IF NOT EXISTS idx_hotels_city_status ON hotels(city, status);

CREATE TABLE IF NOT EXISTS hotel_rooms (
    id UUID PRIMARY KEY,
    hotel_id UUID NOT NULL REFERENCES hotels(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    category VARCHAR(120),
    adults INTEGER NOT NULL DEFAULT 2,
    children INTEGER NOT NULL DEFAULT 0,
    max_guests INTEGER NOT NULL DEFAULT 2,
    base_price NUMERIC(14,2) NOT NULL,
    weekend_price NUMERIC(14,2),
    seasonal_price NUMERIC(14,2),
    extra_bed_price NUMERIC(14,2),
    discount_percent NUMERIC(5,2) NOT NULL DEFAULT 0,
    quantity INTEGER NOT NULL DEFAULT 1,
    available_quantity INTEGER NOT NULL DEFAULT 1,
    min_stay_nights INTEGER NOT NULL DEFAULT 1,
    max_stay_nights INTEGER,
    amenities TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_hotel_rooms_hotel ON hotel_rooms(hotel_id);

CREATE TABLE IF NOT EXISTS hotel_availability (
    id UUID PRIMARY KEY,
    room_id UUID NOT NULL REFERENCES hotel_rooms(id) ON DELETE CASCADE,
    date DATE NOT NULL,
    available_units INTEGER NOT NULL,
    blocked BOOLEAN NOT NULL DEFAULT FALSE,
    note VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_hotel_avail_room_date UNIQUE (room_id, date)
);
CREATE INDEX IF NOT EXISTS idx_hotel_avail_room_date ON hotel_availability(room_id, date);

-- ============================ HOSTELS ============================
CREATE TABLE IF NOT EXISTS hostels (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    gender_policy VARCHAR(20) NOT NULL DEFAULT 'MIXED',
    address_line1 VARCHAR(512),
    city VARCHAR(120) NOT NULL,
    state VARCHAR(120),
    country VARCHAR(120) NOT NULL DEFAULT 'India',
    pincode VARCHAR(20),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    maps_link VARCHAR(1024),
    contact_number VARCHAR(40),
    contact_email VARCHAR(255),
    reception_hours VARCHAR(120),
    amenities TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_hostels_partner ON hostels(partner_id);
CREATE INDEX IF NOT EXISTS idx_hostels_city_status ON hostels(city, status);

CREATE TABLE IF NOT EXISTS hostel_dorms (
    id UUID PRIMARY KEY,
    hostel_id UUID NOT NULL REFERENCES hostels(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    gender_policy VARCHAR(20) NOT NULL DEFAULT 'MIXED',
    capacity INTEGER NOT NULL,
    price_per_bed NUMERIC(14,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_hostel_dorms_hostel ON hostel_dorms(hostel_id);

CREATE TABLE IF NOT EXISTS hostel_beds (
    id UUID PRIMARY KEY,
    dorm_id UUID NOT NULL REFERENCES hostel_dorms(id) ON DELETE CASCADE,
    label VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_hostel_beds_dorm ON hostel_beds(dorm_id);

CREATE TABLE IF NOT EXISTS hostel_private_rooms (
    id UUID PRIMARY KEY,
    hostel_id UUID NOT NULL REFERENCES hostels(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    max_guests INTEGER NOT NULL DEFAULT 2,
    base_price NUMERIC(14,2) NOT NULL,
    quantity INTEGER NOT NULL DEFAULT 1,
    available_quantity INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_hostel_private_rooms_hostel ON hostel_private_rooms(hostel_id);

CREATE TABLE IF NOT EXISTS hostel_availability (
    id UUID PRIMARY KEY,
    bed_id UUID NOT NULL REFERENCES hostel_beds(id) ON DELETE CASCADE,
    date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'RESERVED',
    booking_id UUID,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_hostel_avail_bed_date UNIQUE (bed_id, date)
);
CREATE INDEX IF NOT EXISTS idx_hostel_avail_bed_date ON hostel_availability(bed_id, date);

-- ============================ HOUSES ============================
CREATE TABLE IF NOT EXISTS houses (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    house_type VARCHAR(20) NOT NULL DEFAULT 'ENTIRE_HOME',
    bedrooms INTEGER NOT NULL DEFAULT 1,
    bathrooms INTEGER NOT NULL DEFAULT 1,
    max_guests INTEGER NOT NULL DEFAULT 2,
    kitchen BOOLEAN NOT NULL DEFAULT FALSE,
    parking BOOLEAN NOT NULL DEFAULT FALSE,
    wifi BOOLEAN NOT NULL DEFAULT FALSE,
    air_conditioning BOOLEAN NOT NULL DEFAULT FALSE,
    pet_friendly BOOLEAN NOT NULL DEFAULT FALSE,
    house_rules TEXT,
    address_line1 VARCHAR(512),
    city VARCHAR(120) NOT NULL,
    state VARCHAR(120),
    country VARCHAR(120) NOT NULL DEFAULT 'India',
    pincode VARCHAR(20),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    maps_link VARCHAR(1024),
    base_price NUMERIC(14,2) NOT NULL,
    weekend_price NUMERIC(14,2),
    cleaning_fee NUMERIC(14,2),
    security_deposit NUMERIC(14,2),
    extra_guest_fee NUMERIC(14,2),
    min_stay_nights INTEGER NOT NULL DEFAULT 1,
    max_stay_nights INTEGER,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_houses_partner ON houses(partner_id);
CREATE INDEX IF NOT EXISTS idx_houses_city_status ON houses(city, status);

CREATE TABLE IF NOT EXISTS house_calendar (
    id UUID PRIMARY KEY,
    house_id UUID NOT NULL REFERENCES houses(id) ON DELETE CASCADE,
    date DATE NOT NULL,
    booked BOOLEAN NOT NULL DEFAULT FALSE,
    blocked BOOLEAN NOT NULL DEFAULT FALSE,
    cleaning_day BOOLEAN NOT NULL DEFAULT FALSE,
    price_override NUMERIC(14,2),
    booking_id UUID,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_house_calendar_house_date UNIQUE (house_id, date)
);
CREATE INDEX IF NOT EXISTS idx_house_calendar_house_date ON house_calendar(house_id, date);

-- ============================ SHARED ============================
CREATE TABLE IF NOT EXISTS property_images (
    id UUID PRIMARY KEY,
    owner_type VARCHAR(32) NOT NULL,
    owner_id UUID NOT NULL,
    url TEXT NOT NULL,
    public_id VARCHAR(255),
    sort_order INTEGER NOT NULL DEFAULT 0,
    thumbnail BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_property_images_owner ON property_images(owner_type, owner_id, sort_order);

CREATE TABLE IF NOT EXISTS seasonal_pricing (
    id UUID PRIMARY KEY,
    unit_type VARCHAR(32) NOT NULL,
    unit_id UUID NOT NULL,
    label VARCHAR(255),
    period_type VARCHAR(16) NOT NULL DEFAULT 'SEASONAL',
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    price NUMERIC(14,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_seasonal_pricing_unit ON seasonal_pricing(unit_type, unit_id, start_date, end_date);

CREATE TABLE IF NOT EXISTS blocked_dates (
    id UUID PRIMARY KEY,
    unit_type VARCHAR(32) NOT NULL,
    unit_id UUID NOT NULL,
    date DATE NOT NULL,
    reason VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_blocked_dates_unit_date UNIQUE (unit_type, unit_id, date)
);
CREATE INDEX IF NOT EXISTS idx_blocked_dates_unit ON blocked_dates(unit_type, unit_id, date);

CREATE TABLE IF NOT EXISTS amenities (
    id UUID PRIMARY KEY,
    amenity_key VARCHAR(64) NOT NULL,
    label VARCHAR(255) NOT NULL,
    category VARCHAR(120),
    icon VARCHAR(120),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_amenities_key UNIQUE (amenity_key)
);

CREATE TABLE IF NOT EXISTS property_reviews (
    id UUID PRIMARY KEY,
    property_type VARCHAR(32) NOT NULL,
    property_id UUID NOT NULL,
    user_id UUID NOT NULL,
    booking_id UUID,
    guest_name VARCHAR(255),
    rating INTEGER NOT NULL,
    comment TEXT,
    partner_reply TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_property_reviews_property ON property_reviews(property_type, property_id, created_at);
CREATE INDEX IF NOT EXISTS idx_property_reviews_user ON property_reviews(user_id);

-- Seed the master amenity catalog used by property forms
INSERT INTO amenities (id, amenity_key, label, category, icon, active, created_at, updated_at, deleted)
VALUES
    (gen_random_uuid(), 'WIFI', 'WiFi', 'PROPERTY', 'wifi', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'PARKING', 'Parking', 'PROPERTY', 'parking', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'POOL', 'Swimming Pool', 'PROPERTY', 'pool', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'RESTAURANT', 'Restaurant', 'PROPERTY', 'utensils', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'GYM', 'Gym', 'PROPERTY', 'dumbbell', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'SPA', 'Spa', 'PROPERTY', 'flower', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'LAUNDRY', 'Laundry', 'PROPERTY', 'shirt', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'ROOM_SERVICE', 'Room Service', 'ROOM', 'bell', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'PET_FRIENDLY', 'Pet Friendly', 'PROPERTY', 'paw', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'AIRPORT_PICKUP', 'Airport Pickup', 'PROPERTY', 'plane', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'KITCHEN', 'Kitchen', 'PROPERTY', 'cooking-pot', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'LOCKERS', 'Lockers', 'PROPERTY', 'lock', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'COMMON_AREA', 'Common Area', 'PROPERTY', 'sofa', TRUE, now(), now(), FALSE),
    (gen_random_uuid(), 'AC', 'Air Conditioning', 'ROOM', 'snowflake', TRUE, now(), now(), FALSE)
ON CONFLICT (amenity_key) DO NOTHING;
