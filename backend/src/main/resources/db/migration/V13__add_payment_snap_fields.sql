-- Add Midtrans Snap fields to payments table
ALTER TABLE payments ADD COLUMN pg_snap_token VARCHAR(500);
ALTER TABLE payments ADD COLUMN pg_redirect_url VARCHAR(500);
