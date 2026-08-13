ALTER TABLE payments ADD COLUMN idempotency_key VARCHAR(64);
ALTER TABLE donations ADD COLUMN idempotency_key VARCHAR(64);

CREATE UNIQUE INDEX IF NOT EXISTS idx_payments_idempotency_key ON payments (idempotency_key);
CREATE UNIQUE INDEX IF NOT EXISTS idx_donations_idempotency_key ON donations (idempotency_key);
