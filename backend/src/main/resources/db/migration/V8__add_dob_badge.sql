ALTER TABLE users ADD COLUMN is_disability_owned BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN disability_description VARCHAR(500);
ALTER TABLE users ADD COLUMN badge_verified_at TIMESTAMP;

CREATE INDEX idx_users_disability_owned ON users(is_disability_owned);
