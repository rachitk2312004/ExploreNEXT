-- Phase 6: Bus operator vertical.
-- Independent of taxi/accommodation. Reuses shared platform tables for moderation,
-- documents, featured listings, property_reviews, property_images, platform_refund.

-- ============================ BUS OPERATORS ============================
CREATE TABLE IF NOT EXISTS bus_operators (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    operating_regions TEXT,
    base_region VARCHAR(255) NOT NULL,
    country VARCHAR(120) NOT NULL DEFAULT 'India',
    contact_number VARCHAR(40),
    contact_email VARCHAR(255),
    gst_number VARCHAR(64),
    license_number VARCHAR(120),
    insurance_number VARCHAR(120),
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    base_fare NUMERIC(14,2) NOT NULL DEFAULT 0,
    per_km_rate NUMERIC(14,2) NOT NULL DEFAULT 0,
    weekend_surcharge_percent NUMERIC(6,2) NOT NULL DEFAULT 0,
    seasonal_multiplier NUMERIC(5,2) NOT NULL DEFAULT 1,
    platform_fee_percent NUMERIC(6,2) NOT NULL DEFAULT 5,
    gst_percent NUMERIC(6,2) NOT NULL DEFAULT 5,
    cover_image_url TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    moderation_note TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_bus_operators_partner ON bus_operators(partner_id);
CREATE INDEX IF NOT EXISTS idx_bus_operators_region_status ON bus_operators(base_region, status);

-- ============================ BUSES (FLEET) ============================
CREATE TABLE IF NOT EXISTS buses (
    id UUID PRIMARY KEY,
    operator_id UUID NOT NULL REFERENCES bus_operators(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    registration_number VARCHAR(64) NOT NULL,
    bus_type VARCHAR(20) NOT NULL DEFAULT 'SEATER',
    capacity INTEGER NOT NULL DEFAULT 40,
    amenities TEXT,
    layout_type VARCHAR(20) NOT NULL DEFAULT 'TWO_BY_TWO',
    seat_layout_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    cover_image_url TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_buses_operator ON buses(operator_id);

-- ============================ BUS ROUTES ============================
CREATE TABLE IF NOT EXISTS bus_routes (
    id UUID PRIMARY KEY,
    operator_id UUID NOT NULL REFERENCES bus_operators(id) ON DELETE CASCADE,
    name VARCHAR(255),
    origin VARCHAR(255) NOT NULL,
    destination VARCHAR(255) NOT NULL,
    origin_lat DOUBLE PRECISION,
    origin_lng DOUBLE PRECISION,
    destination_lat DOUBLE PRECISION,
    destination_lng DOUBLE PRECISION,
    intermediate_stops TEXT,
    distance_km NUMERIC(10,2) NOT NULL DEFAULT 0,
    duration_minutes INTEGER NOT NULL DEFAULT 0,
    frequency VARCHAR(30) NOT NULL DEFAULT 'DAILY',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_bus_routes_operator ON bus_routes(operator_id);
CREATE INDEX IF NOT EXISTS idx_bus_routes_origin_dest ON bus_routes(origin, destination);

-- ============================ BUS TRIPS ============================
CREATE TABLE IF NOT EXISTS bus_trips (
    id UUID PRIMARY KEY,
    route_id UUID NOT NULL REFERENCES bus_routes(id) ON DELETE CASCADE,
    bus_id UUID NOT NULL REFERENCES buses(id) ON DELETE CASCADE,
    operator_id UUID NOT NULL REFERENCES bus_operators(id) ON DELETE CASCADE,
    partner_id UUID NOT NULL,
    departure_at TIMESTAMPTZ NOT NULL,
    arrival_at TIMESTAMPTZ NOT NULL,
    base_fare NUMERIC(14,2) NOT NULL DEFAULT 0,
    sleeper_fare NUMERIC(14,2),
    seater_fare NUMERIC(14,2),
    total_seats INTEGER NOT NULL DEFAULT 0,
    available_seats INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    recurring_group_id UUID,
    recurring_rule TEXT,
    cancelled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_bus_trips_route ON bus_trips(route_id, departure_at);
CREATE INDEX IF NOT EXISTS idx_bus_trips_operator ON bus_trips(operator_id, departure_at);
CREATE INDEX IF NOT EXISTS idx_bus_trips_bus_time ON bus_trips(bus_id, departure_at);
CREATE INDEX IF NOT EXISTS idx_bus_trips_departure ON bus_trips(departure_at);

-- ============================ BUS BOOKINGS ============================
CREATE TABLE IF NOT EXISTS bus_bookings (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    trip_id UUID NOT NULL REFERENCES bus_trips(id) ON DELETE CASCADE,
    operator_id UUID NOT NULL REFERENCES bus_operators(id) ON DELETE CASCADE,
    partner_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    boarding_point VARCHAR(255),
    dropping_point VARCHAR(255),
    passenger_count INTEGER NOT NULL DEFAULT 1,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    base_fare NUMERIC(14,2) NOT NULL DEFAULT 0,
    distance_fare NUMERIC(14,2) NOT NULL DEFAULT 0,
    seat_class_surcharge NUMERIC(14,2) NOT NULL DEFAULT 0,
    weekend_surcharge NUMERIC(14,2) NOT NULL DEFAULT 0,
    seasonal_surcharge NUMERIC(14,2) NOT NULL DEFAULT 0,
    fare_subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
    coupon_code VARCHAR(64),
    coupon_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    platform_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    guest_name VARCHAR(255),
    guest_phone VARCHAR(40),
    notes TEXT,
    confirmed_at TIMESTAMPTZ,
    boarded_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    cancellation_reason VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_bus_bookings_user ON bus_bookings(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_bus_bookings_trip ON bus_bookings(trip_id);
CREATE INDEX IF NOT EXISTS idx_bus_bookings_operator ON bus_bookings(operator_id, created_at);

-- ============================ SEAT RESERVATIONS (conflict prevention) ============================
CREATE TABLE IF NOT EXISTS bus_booking_seats (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bus_bookings(id) ON DELETE CASCADE,
    trip_id UUID NOT NULL REFERENCES bus_trips(id) ON DELETE CASCADE,
    seat_number VARCHAR(16) NOT NULL,
    seat_class VARCHAR(20),
    passenger_name VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_bus_trip_seat UNIQUE (trip_id, seat_number)
);
CREATE INDEX IF NOT EXISTS idx_bus_booking_seats_booking ON bus_booking_seats(booking_id);
