-- V10: Schema-per-module adoption (Spring Modulith alignment).
-- Safe for existing DBs (V1-V9 already applied in public) and for fresh DBs.
-- Legacy V1-V9 remain immutable; this migration moves objects to module schemas.

CREATE SCHEMA IF NOT EXISTS identity;
CREATE SCHEMA IF NOT EXISTS catalog;
CREATE SCHEMA IF NOT EXISTS cart;
CREATE SCHEMA IF NOT EXISTS orders;
CREATE SCHEMA IF NOT EXISTS payments;
CREATE SCHEMA IF NOT EXISTS notifications;
CREATE SCHEMA IF NOT EXISTS events;

-- identity
ALTER TABLE IF EXISTS public.users SET SCHEMA identity;
ALTER TABLE IF EXISTS public.web_sessions SET SCHEMA identity;

-- catalog
ALTER TABLE IF EXISTS public.categories SET SCHEMA catalog;
ALTER TABLE IF EXISTS public.products SET SCHEMA catalog;

-- cart
ALTER TABLE IF EXISTS public.carts SET SCHEMA cart;
ALTER TABLE IF EXISTS public.cart_items SET SCHEMA cart;

-- orders
ALTER TABLE IF EXISTS public.orders SET SCHEMA orders;
ALTER TABLE IF EXISTS public.order_items SET SCHEMA orders;

-- payments
ALTER TABLE IF EXISTS public.payment_intents SET SCHEMA payments;

-- notifications
ALTER TABLE IF EXISTS public.notifications SET SCHEMA notifications;

-- Spring Modulith event publication outbox (previously created in public by V3)
ALTER TABLE IF EXISTS public.event_publication SET SCHEMA events;

-- If event_publication did not exist in public (edge case), create it in events schema.
-- DDL mirrors V3 (Spring Modulith 2.2 PostgreSQL schema) so Flyway remains single source of truth.
CREATE TABLE IF NOT EXISTS events.event_publication
(
  id                     UUID NOT NULL,
  listener_id            TEXT NOT NULL,
  event_type             TEXT NOT NULL,
  serialized_event       TEXT NOT NULL,
  publication_date       TIMESTAMP WITH TIME ZONE NOT NULL,
  completion_date        TIMESTAMP WITH TIME ZONE,
  status                 TEXT,
  completion_attempts    INT,
  last_resubmission_date TIMESTAMP WITH TIME ZONE,
  PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS event_publication_serialized_event_hash_idx
    ON events.event_publication USING hash (serialized_event);
CREATE INDEX IF NOT EXISTS event_publication_by_completion_date_idx
    ON events.event_publication (completion_date);
