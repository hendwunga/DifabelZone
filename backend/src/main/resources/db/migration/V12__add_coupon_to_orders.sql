-- Add coupon fields to orders table
ALTER TABLE orders ADD COLUMN coupon_code VARCHAR(50);
ALTER TABLE orders ADD COLUMN coupon_discount NUMERIC(10,2);
