ALTER TABLE reviews ADD COLUMN accessibility_rating INTEGER;
CREATE INDEX IF NOT EXISTS idx_reviews_accessibility_rating ON reviews(accessibility_rating);
