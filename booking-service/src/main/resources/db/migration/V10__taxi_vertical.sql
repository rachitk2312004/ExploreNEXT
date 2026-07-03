-- Phase 5: Taxi vertical (first transport vertical).
-- Independent of accommodation tables. Reuses the shared platform tables for
-- moderation_history, verification_documents, featured_listing, property_reviews,
-- property_images (polymorphic), and platform_refund.

-- ============================ TAXI OPERATORS ============================
CREATE TABLE IF NOT EXISTS taxi_operators (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    operating_cities TEXT,
    base_city VARCHAR(255) NOT NULL,
    country VARCHAR(120) NOT NULL DEFAULT 'India',
    operating_hours VARCHAR(120),
    contact_number VARCHAR(40),
    contact_email VARCHAR(255),
    gst_number VARCHAR(64),
    license_number VARCHAR(120),
    insurance_number VARCHAR(120),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    night_surcharge_percent NUMERIC(6,2) NOT NULL DEFAULT 0,
    night_start_hour INTEGER NOT NULL DEFAULT 22,
    night_end_hour INTEGER NOT NULL DEFAULT 5,
    airport_surcharge NUMERIC(14,2) DEFAULT 0,
    waiting_charge_per_minute NUMERIC(14,2) DEFAULT 0,
    surge_multiplier NUMERIC(5,2) NOT NULL DEFAULT 1,
    minimum_fare NUMERIC(14,2) DEFAULT 0,
    instant_book BOOLEAN NOT NULL DEFAULT FALSE,
    cover_image_url TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    moderation_note TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_taxi_operators_partner ON taxi_operators(partner_id);
CREATE INDEX IF NOT EXISTS idx_taxi_operators_city_status ON taxi_operators(base_city, status);

-- ============================ VEHICLES ============================
CREATE TABLE IF NOT EXISTS vehicles (
    id UUID PRIMARY KEY,
    operator_id UUID NOT NULL REFERENCES taxi_operators(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    registration_number VARCHAR(64) NOT NULL,
    category VARCHAR(20) NOT NULL DEFAULT 'SEDAN',
    fuel_type VARCHAR(20),
    transmission VARCHAR(20),
    seats INTEGER NOT NULL DEFAULT 4,
    luggage_capacity INTEGER NOT NULL DEFAULT 1,
    air_conditioning BOOLEAN NOT NULL DEFAULT TRUE,
    color VARCHAR(64),
    base_fare NUMERIC(14,2) NOT NULL DEFAULT 0,
    per_km_rate NUMERIC(14,2) NOT NULL DEFAULT 0,
    per_minute_rate NUMERIC(14,2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    cover_image_url TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_vehicles_operator ON vehicles(operator_id);
CREATE INDEX IF NOT EXISTS idx_vehicles_category ON vehicles(category);

-- ============================ DRIVERS ============================
CREATE TABLE IF NOT EXISTS drivers (
    id UUID PRIMARY KEY,
    operator_id UUID NOT NULL REFERENCES taxi_operators(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    license_number VARCHAR(120) NOT NULL,
    phone VARCHAR(40),
    languages TEXT,
    experience_years INTEGER NOT NULL DEFAULT 0,
    rating NUMERIC(3,2),
    assigned_vehicle_id UUID,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    available BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    photo_url TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_drivers_operator ON drivers(operator_id);

-- ============================ TAXI BOOKINGS (RIDES) ============================
CREATE TABLE IF NOT EXISTS taxi_bookings (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    operator_id UUID NOT NULL REFERENCES taxi_operators(id) ON DELETE CASCADE,
    partner_id UUID NOT NULL,
    vehicle_id UUID,
    driver_id UUID,
    service_type VARCHAR(30) NOT NULL DEFAULT 'CITY_RIDE',
    requested_category VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    pickup_address VARCHAR(512) NOT NULL,
    pickup_lat DOUBLE PRECISION,
    pickup_lng DOUBLE PRECISION,
    destination_address VARCHAR(512),
    destination_lat DOUBLE PRECISION,
    destination_lng DOUBLE PRECISION,
    scheduled_at TIMESTAMPTZ NOT NULL,
    scheduled_now BOOLEAN NOT NULL DEFAULT TRUE,
    passengers INTEGER NOT NULL DEFAULT 1,
    rental_hours INTEGER,
    estimated_distance_km NUMERIC(10,2),
    estimated_duration_minutes INTEGER,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    base_fare NUMERIC(14,2) NOT NULL DEFAULT 0,
    distance_fare NUMERIC(14,2) NOT NULL DEFAULT 0,
    time_fare NUMERIC(14,2) NOT NULL DEFAULT 0,
    surge_multiplier NUMERIC(5,2) NOT NULL DEFAULT 1,
    surge_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    night_charge NUMERIC(14,2) NOT NULL DEFAULT 0,
    airport_charge NUMERIC(14,2) NOT NULL DEFAULT 0,
    waiting_charge NUMERIC(14,2) NOT NULL DEFAULT 0,
    toll_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    fare_subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
    coupon_code VARCHAR(64),
    coupon_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    platform_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    guest_name VARCHAR(255),
    guest_phone VARCHAR(40),
    notes TEXT,
    accepted_at TIMESTAMPTZ,
    assigned_at TIMESTAMPTZ,
    arriving_at TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    cancellation_reason VARCHAR(512),
    request_expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_taxi_bookings_user ON taxi_bookings(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_taxi_bookings_operator ON taxi_bookings(operator_id, created_at);
CREATE INDEX IF NOT EXISTS idx_taxi_bookings_partner ON taxi_bookings(partner_id, created_at);
CREATE INDEX IF NOT EXISTS idx_taxi_bookings_vehicle_time ON taxi_bookings(vehicle_id, scheduled_at);
CREATE INDEX IF NOT EXISTS idx_taxi_bookings_driver_time ON taxi_bookings(driver_id, scheduled_at);
