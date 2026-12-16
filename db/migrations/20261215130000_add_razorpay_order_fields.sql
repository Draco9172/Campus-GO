-- migrate:up
ALTER TABLE orders ADD COLUMN razorpay_order_id TEXT;
ALTER TABLE orders ADD COLUMN razorpay_payment_id TEXT;
CREATE UNIQUE INDEX idx_orders_razorpay_order_id ON orders (razorpay_order_id) WHERE razorpay_order_id IS NOT NULL;
CREATE UNIQUE INDEX idx_orders_razorpay_payment_id ON orders (razorpay_payment_id) WHERE razorpay_payment_id IS NOT NULL;

-- migrate:down
DROP INDEX IF EXISTS idx_orders_razorpay_payment_id;
DROP INDEX IF EXISTS idx_orders_razorpay_order_id;
ALTER TABLE orders DROP COLUMN IF EXISTS razorpay_payment_id;
ALTER TABLE orders DROP COLUMN IF EXISTS razorpay_order_id;
