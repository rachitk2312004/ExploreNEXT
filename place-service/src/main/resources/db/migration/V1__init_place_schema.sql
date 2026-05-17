-- Categories
CREATE TABLE categories (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    slug VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    icon_url TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

-- Places
CREATE TABLE places (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(280) NOT NULL UNIQUE,
    short_description VARCHAR(500),
    full_description TEXT,
    address TEXT,
    landmark VARCHAR(255),
    city VARCHAR(100) NOT NULL,
    district VARCHAR(100),
    state VARCHAR(100),
    country VARCHAR(100) NOT NULL DEFAULT 'India',
    postal_code VARCHAR(20),
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    google_maps_link TEXT,
    website_url TEXT,
    contact_number VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    source VARCHAR(20) NOT NULL DEFAULT 'ADMIN',
    submitted_by_user_id UUID,
    rejection_reason TEXT,
    average_rating DECIMAL(3,2) NOT NULL DEFAULT 0,
    total_reviews INT NOT NULL DEFAULT 0,
    rating_1 INT NOT NULL DEFAULT 0,
    rating_2 INT NOT NULL DEFAULT 0,
    rating_3 INT NOT NULL DEFAULT 0,
    rating_4 INT NOT NULL DEFAULT 0,
    rating_5 INT NOT NULL DEFAULT 0,
    adventure_level INT,
    family_friendly BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE place_categories (
    place_id UUID NOT NULL REFERENCES places(id) ON DELETE CASCADE,
    category_id UUID NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    PRIMARY KEY (place_id, category_id)
);

CREATE TABLE place_media (
    id UUID PRIMARY KEY,
    place_id UUID NOT NULL REFERENCES places(id) ON DELETE CASCADE,
    media_url TEXT NOT NULL,
    media_type VARCHAR(20) NOT NULL,
    thumbnail_url TEXT,
    public_id VARCHAR(255) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE place_timings (
    id UUID PRIMARY KEY,
    place_id UUID NOT NULL UNIQUE REFERENCES places(id) ON DELETE CASCADE,
    opening_time TIME,
    closing_time TIME,
    closed_days VARCHAR(100),
    seasonal_availability TEXT,
    best_visit_time VARCHAR(100),
    recommended_duration VARCHAR(50),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE place_tickets (
    id UUID PRIMARY KEY,
    place_id UUID NOT NULL UNIQUE REFERENCES places(id) ON DELETE CASCADE,
    entry_fee DECIMAL(12,2),
    currency VARCHAR(10) DEFAULT 'INR',
    free_entry BOOLEAN NOT NULL DEFAULT FALSE,
    adult_price DECIMAL(12,2),
    child_price DECIMAL(12,2),
    foreign_tourist_price DECIMAL(12,2),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE place_restrictions (
    id UUID PRIMARY KEY,
    place_id UUID NOT NULL UNIQUE REFERENCES places(id) ON DELETE CASCADE,
    min_age INT,
    max_age INT,
    gender_restriction VARCHAR(50),
    accessibility_info TEXT,
    pets_allowed BOOLEAN,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE user_place_submissions (
    id UUID PRIMARY KEY,
    place_id UUID NOT NULL REFERENCES places(id),
    user_id UUID NOT NULL,
    submission_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE user_place_visits (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    place_id UUID NOT NULL REFERENCES places(id),
    visited_at TIMESTAMPTZ NOT NULL,
    booking_reference VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    UNIQUE (user_id, place_id)
);

CREATE TABLE reviews (
    id UUID PRIMARY KEY,
    place_id UUID NOT NULL REFERENCES places(id),
    user_id UUID NOT NULL,
    rating INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    title VARCHAR(255),
    content TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE review_comments (
    id UUID PRIMARY KEY,
    review_id UUID NOT NULL REFERENCES reviews(id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE review_media (
    id UUID PRIMARY KEY,
    review_id UUID NOT NULL REFERENCES reviews(id) ON DELETE CASCADE,
    media_url TEXT NOT NULL,
    media_type VARCHAR(20) NOT NULL,
    public_id VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE moderation_logs (
    id UUID PRIMARY KEY,
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL,
    performed_by UUID NOT NULL,
    reason TEXT,
    previous_status VARCHAR(20),
    new_status VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX idx_places_city ON places(city) WHERE deleted = FALSE AND status = 'APPROVED';
CREATE INDEX idx_places_state ON places(state) WHERE deleted = FALSE;
CREATE INDEX idx_places_status ON places(status);
CREATE INDEX idx_places_slug ON places(slug);
CREATE INDEX idx_places_location ON places(latitude, longitude);
CREATE INDEX idx_places_rating ON places(average_rating DESC);
CREATE INDEX idx_reviews_place ON reviews(place_id);
CREATE INDEX idx_reviews_status ON reviews(status);

-- Seed default categories
INSERT INTO categories (id, name, slug, description, active, created_at, updated_at, deleted) VALUES
(gen_random_uuid(), 'Lakes', 'lakes', 'Scenic lakes and water bodies', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Desert', 'desert', 'Desert landscapes and dunes', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Malls', 'malls', 'Shopping malls', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Local Markets', 'local-markets', 'Local bazaars and markets', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Pot Making', 'pot-making', 'Pottery and craft experiences', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Clubs & Bars', 'clubs-bars', 'Nightlife venues', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Treks', 'treks', 'Trekking trails', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Massage Parlours', 'massage-parlours', 'Spa and massage', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Adventure Sports', 'adventure-sports', 'Adventure activities', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Water Parks', 'water-parks', 'Water parks', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Cafes', 'cafes', 'Cafes and coffee spots', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Temples', 'temples', 'Temples and shrines', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Religious Places', 'religious-places', 'Religious sites', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Historical Places', 'historical-places', 'Historical landmarks', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Forts', 'forts', 'Forts and citadels', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Museums', 'museums', 'Museums', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Waterfalls', 'waterfalls', 'Waterfalls', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Beaches', 'beaches', 'Beaches', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Wildlife Parks', 'wildlife-parks', 'Wildlife sanctuaries', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Zoo', 'zoo', 'Zoos', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Snow Activities', 'snow-activities', 'Snow sports and activities', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Parks', 'parks', 'Parks and gardens', TRUE, NOW(), NOW(), FALSE),
(gen_random_uuid(), 'Others', 'others', 'Other attractions', TRUE, NOW(), NOW(), FALSE);
