-- Phase 12 performance hardening: add missing FK / lookup indexes.
-- See note in auth-service V5 about CONCURRENTLY for large production tables.

CREATE INDEX IF NOT EXISTS idx_reviews_user ON reviews(user_id);
CREATE INDEX IF NOT EXISTS idx_review_comments_review ON review_comments(review_id);
CREATE INDEX IF NOT EXISTS idx_review_media_review ON review_media(review_id);
CREATE INDEX IF NOT EXISTS idx_place_media_place ON place_media(place_id);
CREATE INDEX IF NOT EXISTS idx_place_categories_category ON place_categories(category_id);
CREATE INDEX IF NOT EXISTS idx_user_place_submissions_place ON user_place_submissions(place_id);
CREATE INDEX IF NOT EXISTS idx_user_place_submissions_user ON user_place_submissions(user_id);
