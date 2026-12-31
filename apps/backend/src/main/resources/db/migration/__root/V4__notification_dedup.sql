-- Notifications are produced by at-least-once domain events, so deduplicate at the source:
-- one notification of each type per order. The partial index keeps manual notifications
-- (order_id IS NULL) unrestricted.
CREATE UNIQUE INDEX IF NOT EXISTS uq_notifications_order_type
    ON notifications (order_id, type)
    WHERE order_id IS NOT NULL;
