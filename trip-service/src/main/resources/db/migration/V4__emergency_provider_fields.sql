-- Emergency locations: persist provider provenance; never invent POIs.
ALTER TABLE emergency_locations
    ADD COLUMN IF NOT EXISTS provider_place_id VARCHAR(255),
    ADD COLUMN IF NOT EXISTS source VARCHAR(40);

CREATE INDEX IF NOT EXISTS idx_emergency_trip_type_active
    ON emergency_locations (trip_id, location_type)
    WHERE deleted = false;
