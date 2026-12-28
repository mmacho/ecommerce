-- Audit fields (created_by/updated_by) and missing version/updated_at columns.
-- Existing rows get version=0 and updated_at=created_at where applicable.

ALTER TABLE users
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID;
UPDATE users SET updated_at = created_at WHERE updated_at <> created_at;
ALTER TABLE users ALTER COLUMN updated_at DROP DEFAULT;

ALTER TABLE categories
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID;
ALTER TABLE categories ALTER COLUMN created_at DROP DEFAULT;
ALTER TABLE categories ALTER COLUMN updated_at DROP DEFAULT;

ALTER TABLE products
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID;

ALTER TABLE carts
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID;

ALTER TABLE cart_items
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID;
ALTER TABLE cart_items ALTER COLUMN created_at DROP DEFAULT;
ALTER TABLE cart_items ALTER COLUMN updated_at DROP DEFAULT;

ALTER TABLE orders
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID;

ALTER TABLE order_items
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID;
ALTER TABLE order_items ALTER COLUMN created_at DROP DEFAULT;
ALTER TABLE order_items ALTER COLUMN updated_at DROP DEFAULT;

ALTER TABLE payment_intents
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID;

ALTER TABLE notifications
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN created_by UUID,
    ADD COLUMN updated_by UUID;
UPDATE notifications SET updated_at = created_at;
ALTER TABLE notifications ALTER COLUMN updated_at DROP DEFAULT;
