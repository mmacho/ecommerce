-- ShopStack initial schema.
-- Rules: every table has a primary key, every foreign key used for lookups is indexed,
-- and enum-ish columns are varchar so Java enums own the allowed values.

CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- identity -------------------------------------------------------------------
CREATE TABLE users (
    id            UUID PRIMARY KEY,
    email         VARCHAR(200) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    display_name  VARCHAR(120) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    version       BIGINT       NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

-- catalog --------------------------------------------------------------------
CREATE TABLE categories (
    id   UUID PRIMARY KEY,
    slug VARCHAR(80)  NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL
);

CREATE TABLE products (
    id          UUID PRIMARY KEY,
    name        VARCHAR(160)   NOT NULL,
    slug        VARCHAR(180)   NOT NULL UNIQUE,
    description VARCHAR(2000)  NOT NULL,
    price       NUMERIC(12, 2) NOT NULL CHECK (price > 0),
    stock       INTEGER        NOT NULL CHECK (stock >= 0),
    category_id UUID           NOT NULL REFERENCES categories (id),
    active      BOOLEAN        NOT NULL,
    version     BIGINT         NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL,
    updated_at  TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_products_category ON products (category_id);
CREATE INDEX idx_products_price ON products (price);
CREATE INDEX idx_products_active_stock ON products (active, stock);
CREATE INDEX idx_products_name_trgm ON products USING gin (lower(name) gin_trgm_ops);
CREATE INDEX idx_products_description_trgm ON products USING gin (lower(description) gin_trgm_ops);

-- cart -----------------------------------------------------------------------
CREATE TABLE carts (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL UNIQUE REFERENCES users (id),
    version    BIGINT      NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE cart_items (
    id           UUID PRIMARY KEY,
    cart_id      UUID           NOT NULL REFERENCES carts (id) ON DELETE CASCADE,
    product_id   UUID           NOT NULL REFERENCES products (id),
    product_name VARCHAR(160)   NOT NULL,
    unit_price   NUMERIC(12, 2) NOT NULL,
    quantity     INTEGER        NOT NULL CHECK (quantity > 0),
    UNIQUE (cart_id, product_id)
);

CREATE INDEX idx_cart_items_cart ON cart_items (cart_id);

-- orders ---------------------------------------------------------------------
-- No FK from orders.payment_intent_id to payment_intents: orders and payments are
-- separate modules. A shared database does not justify coupling their lifecycles.
CREATE TABLE orders (
    id                UUID PRIMARY KEY,
    user_id           UUID           NOT NULL REFERENCES users (id),
    customer_email    VARCHAR(200)   NOT NULL,
    status            VARCHAR(30)    NOT NULL,
    total             NUMERIC(12, 2) NOT NULL,
    payment_intent_id UUID UNIQUE,
    idempotency_key   VARCHAR(120)   NOT NULL UNIQUE,
    failure_reason    VARCHAR(300),
    version           BIGINT         NOT NULL,
    created_at        TIMESTAMPTZ    NOT NULL,
    updated_at        TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_orders_user_created ON orders (user_id, created_at DESC);
CREATE INDEX idx_orders_status ON orders (status);

CREATE TABLE order_items (
    id           UUID PRIMARY KEY,
    order_id     UUID           NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id   UUID           NOT NULL,
    product_name VARCHAR(160)   NOT NULL,
    quantity     INTEGER        NOT NULL CHECK (quantity > 0),
    unit_price   NUMERIC(12, 2) NOT NULL
);

CREATE INDEX idx_order_items_order ON order_items (order_id);

-- payments -------------------------------------------------------------------
CREATE TABLE payment_intents (
    id                  UUID PRIMARY KEY,
    order_id            UUID           NOT NULL,
    user_id             UUID           NOT NULL,
    customer_email      VARCHAR(200)   NOT NULL,
    amount              NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    currency            VARCHAR(3)     NOT NULL,
    status              VARCHAR(20)    NOT NULL,
    provider_reference  VARCHAR(120),
    failure_reason      VARCHAR(300),
    idempotency_key     VARCHAR(120)   NOT NULL UNIQUE,
    version             BIGINT         NOT NULL,
    created_at          TIMESTAMPTZ    NOT NULL,
    updated_at          TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_payment_intents_order ON payment_intents (order_id);
CREATE INDEX idx_payment_intents_status ON payment_intents (status);

-- notifications ---------------------------------------------------------------
CREATE TABLE notifications (
    id         UUID PRIMARY KEY,
    user_id    UUID          NOT NULL,
    order_id   UUID,
    type       VARCHAR(30)   NOT NULL,
    subject    VARCHAR(200)  NOT NULL,
    body       VARCHAR(1000) NOT NULL,
    read       BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_notifications_user_created ON notifications (user_id, created_at DESC);
CREATE INDEX idx_notifications_unread ON notifications (user_id) WHERE read = FALSE;
