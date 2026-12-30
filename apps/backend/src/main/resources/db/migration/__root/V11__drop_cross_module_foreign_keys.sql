-- V11: Drop cross-module FKs (schema-per-module boundary hardening).
-- Rationale: modules communicate by API/events; cross-module DB FKs couple schemas and
-- block independent module extraction. Keep intra-module FKs only.
-- Cross-module references remain as UUID columns validated by application/API.

-- cart -> identity (user ownership validated by auth/API)
ALTER TABLE IF EXISTS cart.carts DROP CONSTRAINT IF EXISTS fk_carts_user_id;

-- cart -> catalog (product validated via CatalogApi)
ALTER TABLE IF EXISTS cart.cart_items DROP CONSTRAINT IF EXISTS fk_cart_items_product_id;

-- orders -> identity (user ownership validated by auth/API)
ALTER TABLE IF EXISTS orders.orders DROP CONSTRAINT IF EXISTS fk_orders_user_id;
