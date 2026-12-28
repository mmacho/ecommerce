-- V6: DBA hardening (comments, missing index). Naming/constraint-policy cleanup tracked in follow-up.
COMMENT ON TABLE users IS 'User accounts (local auth demo; roles USER/ADMIN).';
COMMENT ON COLUMN users.email IS 'Unique login email (case-insensitive uniqueness enforced by app + unique index).';
COMMENT ON COLUMN users.role IS 'Application role: USER or ADMIN.';

COMMENT ON TABLE categories IS 'Product categories.';
COMMENT ON TABLE products IS 'Catalog products (stock managed with optimistic locking).';
COMMENT ON COLUMN products.price IS 'Unit price, EUR, numeric(12,2).';
COMMENT ON COLUMN products.stock IS 'Available units; decremented/reserved during checkout.';
COMMENT ON COLUMN products.active IS 'Soft-visibility flag for catalog listing.';

COMMENT ON TABLE carts IS 'One active cart per user.';
COMMENT ON TABLE cart_items IS 'Cart lines (snapshot of name/price at add time).';

COMMENT ON TABLE orders IS 'Customer orders. payment_intent_id is cross-module reference (no FK).';
COMMENT ON COLUMN orders.status IS 'Order lifecycle: PENDING_PAYMENT/PAID/PAYMENT_FAILED/CANCELLED/EXPIRED.';
COMMENT ON COLUMN orders.idempotency_key IS 'Client idempotency key for place-order retries.';

COMMENT ON TABLE order_items IS 'Order lines (product snapshot).';
COMMENT ON TABLE payment_intents IS 'Payment intents (simulated gateway).';
COMMENT ON COLUMN payment_intents.status IS 'PENDING/SUCCEEDED/FAILED/CANCELLED.';

COMMENT ON TABLE notifications IS 'User notifications created from domain events.';
COMMENT ON COLUMN notifications.type IS 'ORDER_CREATED/PAYMENT_SUCCEEDED/PAYMENT_FAILED.';

-- Missing FK-supporting index
CREATE INDEX IF NOT EXISTS ix_cart_items_product_id ON cart_items (product_id);
-- Normalize known index names (additive/safe metadata rename)
ALTER INDEX IF EXISTS idx_products_category RENAME TO ix_products_category_id;
ALTER INDEX IF EXISTS idx_products_price RENAME TO ix_products_price;
ALTER INDEX IF EXISTS idx_products_active_stock RENAME TO ix_products_active_stock;
ALTER INDEX IF EXISTS idx_products_name_trgm RENAME TO ix_products_name_trgm;
ALTER INDEX IF EXISTS idx_products_description_trgm RENAME TO ix_products_description_trgm;
ALTER INDEX IF EXISTS idx_cart_items_cart RENAME TO ix_cart_items_cart_id;
ALTER INDEX IF EXISTS idx_orders_user_created RENAME TO ix_orders_user_id_created_at;
ALTER INDEX IF EXISTS idx_orders_status RENAME TO ix_orders_status;
ALTER INDEX IF EXISTS idx_order_items_order RENAME TO ix_order_items_order_id;
ALTER INDEX IF EXISTS idx_payment_intents_order RENAME TO ix_payment_intents_order_id;
ALTER INDEX IF EXISTS idx_payment_intents_status RENAME TO ix_payment_intents_status;
ALTER INDEX IF EXISTS idx_notifications_user_created RENAME TO ix_notifications_user_id_created_at;
ALTER INDEX IF EXISTS idx_notifications_unread RENAME TO ix_notifications_user_id_unread;
ALTER INDEX IF EXISTS uq_notifications_order_type RENAME TO ux_notifications_order_id_type;
