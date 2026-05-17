-- Trips
CREATE TABLE trips (
    id UUID PRIMARY KEY,
    owner_user_id UUID NOT NULL,
    title VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    destination_city VARCHAR(100) NOT NULL,
    destination_district VARCHAR(100),
    destination_state VARCHAR(100),
    destination_country VARCHAR(100) NOT NULL DEFAULT 'India',
    destination_lat DOUBLE PRECISION,
    destination_lng DOUBLE PRECISION,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    start_time TIME,
    budget_amount DECIMAL(14,2) NOT NULL,
    budget_type VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    member_count INT NOT NULL DEFAULT 1,
    total_estimated_cost DECIMAL(14,2),
    budget_remaining DECIMAL(14,2),
    within_budget BOOLEAN,
    total_distance_km DECIMAL(10,2),
    share_token VARCHAR(64) UNIQUE,
    duplicated_from_trip_id UUID,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE trip_destinations (
    id UUID PRIMARY KEY,
    trip_id UUID NOT NULL UNIQUE REFERENCES trips(id) ON DELETE CASCADE,
    city VARCHAR(100) NOT NULL,
    district VARCHAR(100),
    state VARCHAR(100),
    country VARCHAR(100) NOT NULL DEFAULT 'India',
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE trip_preferences (
    trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    preference_slug VARCHAR(80) NOT NULL,
    PRIMARY KEY (trip_id, preference_slug)
);

CREATE TABLE saved_trip_members (
    id UUID PRIMARY KEY,
    owner_user_id UUID NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    id_proof_type VARCHAR(30),
    id_number VARCHAR(100),
    id_proof_url TEXT,
    age INT,
    gender VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE trip_members (
    id UUID PRIMARY KEY,
    trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    saved_member_id UUID REFERENCES saved_trip_members(id),
    full_name VARCHAR(150) NOT NULL,
    id_proof_type VARCHAR(30),
    id_number VARCHAR(100),
    id_proof_url TEXT,
    age INT,
    gender VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE trip_transport (
    id UUID PRIMARY KEY,
    trip_id UUID NOT NULL UNIQUE REFERENCES trips(id) ON DELETE CASCADE,
    transport_type VARCHAR(30) NOT NULL,
    preferred BOOLEAN NOT NULL DEFAULT TRUE,
    estimated_cost DECIMAL(12,2),
    estimated_duration_minutes INT,
    comfort_level VARCHAR(20),
    fuel_cost_per_km DECIMAL(8,2),
    toll_estimate DECIMAL(12,2),
    parking_estimate DECIMAL(12,2),
    personal_vehicle_plate VARCHAR(20),
    comparison_json TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE itinerary_days (
    id UUID PRIMARY KEY,
    trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    day_number INT NOT NULL,
    plan_date DATE,
    title VARCHAR(200),
    total_distance_km DECIMAL(10,2),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    UNIQUE (trip_id, day_number)
);

CREATE TABLE itinerary_places (
    id UUID PRIMARY KEY,
    itinerary_day_id UUID NOT NULL REFERENCES itinerary_days(id) ON DELETE CASCADE,
    external_place_id UUID,
    place_name VARCHAR(255) NOT NULL,
    place_slug VARCHAR(280),
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    sequence_order INT NOT NULL,
    arrival_time TIME,
    departure_time TIME,
    visit_duration_minutes INT,
    distance_from_prev_km DECIMAL(8,2),
    entry_fee DECIMAL(10,2),
    category_slug VARCHAR(80),
    open_at_visit BOOLEAN,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE trip_routes (
    id UUID PRIMARY KEY,
    trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    day_number INT,
    from_lat DOUBLE PRECISION NOT NULL,
    from_lng DOUBLE PRECISION NOT NULL,
    to_lat DOUBLE PRECISION NOT NULL,
    to_lng DOUBLE PRECISION NOT NULL,
    distance_km DECIMAL(10,2) NOT NULL,
    duration_minutes INT NOT NULL,
    polyline TEXT,
    transport_type VARCHAR(30),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE budget_estimations (
    id UUID PRIMARY KEY,
    trip_id UUID NOT NULL UNIQUE REFERENCES trips(id) ON DELETE CASCADE,
    transport_cost DECIMAL(12,2) NOT NULL DEFAULT 0,
    stay_cost DECIMAL(12,2) NOT NULL DEFAULT 0,
    food_cost DECIMAL(12,2) NOT NULL DEFAULT 0,
    entry_fees DECIMAL(12,2) NOT NULL DEFAULT 0,
    petrol_cost DECIMAL(12,2) NOT NULL DEFAULT 0,
    rental_cost DECIMAL(12,2) NOT NULL DEFAULT 0,
    toll_cost DECIMAL(12,2) NOT NULL DEFAULT 0,
    parking_cost DECIMAL(12,2) NOT NULL DEFAULT 0,
    emergency_buffer DECIMAL(12,2) NOT NULL DEFAULT 0,
    total_cost DECIMAL(14,2) NOT NULL,
    breakdown_json TEXT,
    optimization_options_json TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE trip_weather (
    id UUID PRIMARY KEY,
    trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    forecast_date DATE NOT NULL,
    temp_min DECIMAL(5,2),
    temp_max DECIMAL(5,2),
    description VARCHAR(200),
    humidity INT,
    alert_type VARCHAR(50),
    alert_message TEXT,
    raw_json TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    UNIQUE (trip_id, forecast_date)
);

CREATE TABLE emergency_locations (
    id UUID PRIMARY KEY,
    trip_id UUID REFERENCES trips(id) ON DELETE CASCADE,
    cache_key VARCHAR(120),
    name VARCHAR(255) NOT NULL,
    location_type VARCHAR(30) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    distance_km DECIMAL(8,2),
    phone VARCHAR(30),
    address TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX idx_trips_owner ON trips(owner_user_id) WHERE deleted = FALSE;
CREATE INDEX idx_trips_status ON trips(status);
CREATE INDEX idx_trip_members_trip ON trip_members(trip_id);
CREATE INDEX idx_saved_members_owner ON saved_trip_members(owner_user_id);
CREATE INDEX idx_itinerary_days_trip ON itinerary_days(trip_id);
CREATE INDEX idx_emergency_trip ON emergency_locations(trip_id);
