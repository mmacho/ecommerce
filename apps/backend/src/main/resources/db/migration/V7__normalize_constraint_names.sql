-- V7: normalize constraint names to explicit convention (pk_/fk_/uq_/ck_).
-- Historical V1-V6 used some system-generated names; this is metadata-only and safe.
-- Conditional renames keep it resilient across environments where names already match.

DO $$ BEGIN
  -- users
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'users_pkey') THEN
    ALTER TABLE users RENAME CONSTRAINT users_pkey TO pk_users;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'users_email_key') THEN
    ALTER TABLE users RENAME CONSTRAINT users_email_key TO uq_users_email;
  END IF;

  -- categories
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'categories_pkey') THEN
    ALTER TABLE categories RENAME CONSTRAINT categories_pkey TO pk_categories;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'categories_slug_key') THEN
    ALTER TABLE categories RENAME CONSTRAINT categories_slug_key TO uq_categories_slug;
  END IF;

  -- products
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'products_pkey') THEN
    ALTER TABLE products RENAME CONSTRAINT products_pkey TO pk_products;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'products_slug_key') THEN
    ALTER TABLE products RENAME CONSTRAINT products_slug_key TO uq_products_slug;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'products_category_id_fkey') THEN
    ALTER TABLE products RENAME CONSTRAINT products_category_id_fkey TO fk_products_category_id;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'products_price_check') THEN
    ALTER TABLE products RENAME CONSTRAINT products_price_check TO ck_products_price_positive;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'products_stock_check') THEN
    ALTER TABLE products RENAME CONSTRAINT products_stock_check TO ck_products_stock_non_negative;
  END IF;

  -- carts
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'carts_pkey') THEN
    ALTER TABLE carts RENAME CONSTRAINT carts_pkey TO pk_carts;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'carts_user_id_key') THEN
    ALTER TABLE carts RENAME CONSTRAINT carts_user_id_key TO uq_carts_user_id;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'carts_user_id_fkey') THEN
    ALTER TABLE carts RENAME CONSTRAINT carts_user_id_fkey TO fk_carts_user_id;
  END IF;

  -- cart_items
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'cart_items_pkey') THEN
    ALTER TABLE cart_items RENAME CONSTRAINT cart_items_pkey TO pk_cart_items;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'cart_items_cart_id_product_id_key') THEN
    ALTER TABLE cart_items RENAME CONSTRAINT cart_items_cart_id_product_id_key TO uq_cart_items_cart_id_product_id;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'cart_items_cart_id_fkey') THEN
    ALTER TABLE cart_items RENAME CONSTRAINT cart_items_cart_id_fkey TO fk_cart_items_cart_id;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'cart_items_product_id_fkey') THEN
    ALTER TABLE cart_items RENAME CONSTRAINT cart_items_product_id_fkey TO fk_cart_items_product_id;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'cart_items_quantity_check') THEN
    ALTER TABLE cart_items RENAME CONSTRAINT cart_items_quantity_check TO ck_cart_items_quantity_positive;
  END IF;

  -- orders
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'orders_pkey') THEN
    ALTER TABLE orders RENAME CONSTRAINT orders_pkey TO pk_orders;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'orders_user_id_fkey') THEN
    ALTER TABLE orders RENAME CONSTRAINT orders_user_id_fkey TO fk_orders_user_id;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'orders_payment_intent_id_key') THEN
    ALTER TABLE orders RENAME CONSTRAINT orders_payment_intent_id_key TO uq_orders_payment_intent_id;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'orders_idempotency_key_key') THEN
    ALTER TABLE orders RENAME CONSTRAINT orders_idempotency_key_key TO uq_orders_idempotency_key;
  END IF;

  -- order_items
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'order_items_pkey') THEN
    ALTER TABLE order_items RENAME CONSTRAINT order_items_pkey TO pk_order_items;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'order_items_order_id_fkey') THEN
    ALTER TABLE order_items RENAME CONSTRAINT order_items_order_id_fkey TO fk_order_items_order_id;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'order_items_quantity_check') THEN
    ALTER TABLE order_items RENAME CONSTRAINT order_items_quantity_check TO ck_order_items_quantity_positive;
  END IF;

  -- payment_intents
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'payment_intents_pkey') THEN
    ALTER TABLE payment_intents RENAME CONSTRAINT payment_intents_pkey TO pk_payment_intents;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'payment_intents_idempotency_key_key') THEN
    ALTER TABLE payment_intents RENAME CONSTRAINT payment_intents_idempotency_key_key TO uq_payment_intents_idempotency_key;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'payment_intents_amount_check') THEN
    ALTER TABLE payment_intents RENAME CONSTRAINT payment_intents_amount_check TO ck_payment_intents_amount_positive;
  END IF;

  -- notifications
  IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'notifications_pkey') THEN
    ALTER TABLE notifications RENAME CONSTRAINT notifications_pkey TO pk_notifications;
  END IF;

  -- align index naming with skill convention (uq_ for unique)
  IF EXISTS (SELECT 1 FROM pg_class WHERE relkind = 'i' AND relname = 'ux_notifications_order_id_type') THEN
    ALTER INDEX ux_notifications_order_id_type RENAME TO uq_notifications_order_id_type;
  END IF;
END $$;