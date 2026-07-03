-- Phase 12 performance hardening: add missing FK / lookup indexes.
-- See note in auth-service V5 about CONCURRENTLY for large production tables.

CREATE INDEX IF NOT EXISTS idx_itinerary_places_day ON itinerary_places(itinerary_day_id);
CREATE INDEX IF NOT EXISTS idx_trip_routes_trip ON trip_routes(trip_id);
CREATE INDEX IF NOT EXISTS idx_trip_members_saved_member ON trip_members(saved_member_id);
