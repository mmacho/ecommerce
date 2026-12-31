-- V1 (orders module): partition orders/order_items by month using UUIDv7-derived partition_date.
-- Expand/contract in one transactional migration (PostgreSQL DDL is transactional).
-- PoC assumption: order IDs are UUIDv7 (or created_at fallback for legacy rows).

CREATE OR REPLACE FUNCTION orders._shopstack_uuidv7_date(p_id uuid)
RETURNS date
LANGUAGE sql
IMMUTABLE
STRICT
AS $$
    SELECT CASE
        WHEN uuid_extract_version(p_id) = 7 THEN to_timestamp(('x' || substr(replace(p_id::text, '-', ''), 1, 12))::bit(48)::bigint / 1000.0)::date
        ELSE NULL
    END
$$;

CREATE TABLE orders.orders_partitioned
(
    id                UUID           NOT NULL,
    partition_date    DATE           NOT NULL,
    user_id           UUID           NOT NULL,
    customer_email    VARCHAR(200)   NOT NULL,
    status            VARCHAR(30)    NOT NULL,
    total             NUMERIC(12, 2) NOT NULL,
    payment_intent_id UUID,
    idempotency_key   VARCHAR(120)   NOT NULL,
    failure_reason    VARCHAR(300),
    version           BIGINT         NOT NULL,
    created_at        TIMESTAMPTZ    NOT NULL,
    updated_at        TIMESTAMPTZ    NOT NULL,
    created_by        UUID,
    updated_by        UUID,
    CONSTRAINT pk_orders_part PRIMARY KEY (id, partition_date),
    CONSTRAINT uq_orders_idempotency_key_part UNIQUE (idempotency_key, partition_date),
    CONSTRAINT uq_orders_payment_intent_id_part UNIQUE (payment_intent_id, partition_date)
) PARTITION BY RANGE (partition_date);

CREATE TABLE orders.order_items_partitioned
(
    id                   UUID           NOT NULL,
    order_partition_date DATE           NOT NULL,
    order_id             UUID           NOT NULL,
    product_id           UUID           NOT NULL,
    product_name         VARCHAR(160)   NOT NULL,
    quantity             INTEGER        NOT NULL,
    unit_price           NUMERIC(12, 2) NOT NULL,
    version              BIGINT         NOT NULL,
    created_at           TIMESTAMPTZ    NOT NULL,
    updated_at           TIMESTAMPTZ    NOT NULL,
    created_by           UUID,
    updated_by           UUID,
    CONSTRAINT pk_order_items_part PRIMARY KEY (id, order_partition_date),
    CONSTRAINT ck_order_items_quantity_positive_part CHECK (quantity > 0),
    CONSTRAINT fk_order_items_order_id_part FOREIGN KEY (order_id, order_partition_date)
        REFERENCES orders.orders_partitioned (id, partition_date) ON DELETE CASCADE
) PARTITION BY RANGE (order_partition_date);

DO $$
DECLARE
    month_start date;
    month_end date;
    part_name text;
    min_date date;
    max_date date;
    start_date date;
    end_date date;
BEGIN
    SELECT min(COALESCE(orders._shopstack_uuidv7_date(id), created_at::date)),
           max(COALESCE(orders._shopstack_uuidv7_date(id), created_at::date))
      INTO min_date, max_date
      FROM orders.orders;

    start_date := date_trunc('month', COALESCE(min_date, CURRENT_DATE))::date;
    end_date := date_trunc('month', COALESCE(max_date, CURRENT_DATE))::date + interval '1 month';
    -- ensure a rolling window for near-future orders
    IF end_date < date_trunc('month', CURRENT_DATE)::date + interval '13 months' THEN
        end_date := (date_trunc('month', CURRENT_DATE)::date + interval '13 months')::date;
    END IF;

    month_start := start_date;
    WHILE month_start < end_date LOOP
        month_end := (month_start + interval '1 month')::date;
        part_name := format('orders_y%sm%s', to_char(month_start, 'YYYY'), to_char(month_start, 'MM'));
        EXECUTE format(
            'CREATE TABLE IF NOT EXISTS orders.%I PARTITION OF orders.orders_partitioned FOR VALUES FROM (%L) TO (%L)',
            part_name, month_start, month_end);
        part_name := format('order_items_y%sm%s', to_char(month_start, 'YYYY'), to_char(month_start, 'MM'));
        EXECUTE format(
            'CREATE TABLE IF NOT EXISTS orders.%I PARTITION OF orders.order_items_partitioned FOR VALUES FROM (%L) TO (%L)',
            part_name, month_start, month_end);
        month_start := month_end;
    END LOOP;
END $$;

-- Safety default partitions (PoC): allow inserts outside the pre-created window.
CREATE TABLE IF NOT EXISTS orders.orders_default PARTITION OF orders.orders_partitioned DEFAULT;
CREATE TABLE IF NOT EXISTS orders.order_items_default PARTITION OF orders.order_items_partitioned DEFAULT;

INSERT INTO orders.orders_partitioned (id, partition_date, user_id, customer_email, status, total,
                                       payment_intent_id, idempotency_key, failure_reason, version, created_at,
                                       updated_at, created_by, updated_by)
SELECT o.id,
       COALESCE(orders._shopstack_uuidv7_date(o.id), o.created_at::date) AS partition_date,
       o.user_id,
       o.customer_email,
       o.status,
       o.total,
       o.payment_intent_id,
       o.idempotency_key,
       o.failure_reason,
       o.version,
       o.created_at,
       o.updated_at,
       o.created_by,
       o.updated_by
FROM orders.orders o;

INSERT INTO orders.order_items_partitioned (id, order_partition_date, order_id, product_id, product_name, quantity,
                                            unit_price, version, created_at, updated_at, created_by, updated_by)
SELECT oi.id,
       COALESCE(orders._shopstack_uuidv7_date(oi.order_id), o.created_at::date) AS order_partition_date,
       oi.order_id,
       oi.product_id,
       oi.product_name,
       oi.quantity,
       oi.unit_price,
       oi.version,
       oi.created_at,
       oi.updated_at,
       oi.created_by,
       oi.updated_by
FROM orders.order_items oi
JOIN orders.orders o ON o.id = oi.order_id;

-- Swap: keep old tables as backup during migration transaction, then drop.
ALTER TABLE orders.order_items RENAME TO order_items_legacy;
ALTER TABLE orders.orders RENAME TO orders_legacy;

ALTER TABLE orders.orders_partitioned RENAME TO orders;
ALTER TABLE orders.order_items_partitioned RENAME TO order_items;

-- Drop legacy tables after successful backfill (also releases old index/constraint names).
DROP TABLE IF EXISTS orders.order_items_legacy;
DROP TABLE IF EXISTS orders.orders_legacy;

ALTER TABLE orders.orders RENAME CONSTRAINT pk_orders_part TO pk_orders;
ALTER TABLE orders.orders RENAME CONSTRAINT uq_orders_idempotency_key_part TO uq_orders_idempotency_key;
ALTER TABLE orders.orders RENAME CONSTRAINT uq_orders_payment_intent_id_part TO uq_orders_payment_intent_id;
ALTER TABLE orders.order_items RENAME CONSTRAINT pk_order_items_part TO pk_order_items;
ALTER TABLE orders.order_items RENAME CONSTRAINT ck_order_items_quantity_positive_part TO ck_order_items_quantity_positive;
ALTER TABLE orders.order_items RENAME CONSTRAINT fk_order_items_order_id_part TO fk_order_items_order_id;

-- Indexes (partitioned indexes are created on parent and propagated).
CREATE INDEX IF NOT EXISTS ix_orders_user_id_created_at ON orders.orders (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS ix_orders_status ON orders.orders (status);
CREATE INDEX IF NOT EXISTS ix_orders_partition_date ON orders.orders (partition_date);
CREATE INDEX IF NOT EXISTS ix_order_items_order_id ON orders.order_items (order_id);
CREATE INDEX IF NOT EXISTS ix_order_items_order_partition_date ON orders.order_items (order_partition_date);

DROP FUNCTION IF EXISTS orders._shopstack_uuidv7_date(uuid);
