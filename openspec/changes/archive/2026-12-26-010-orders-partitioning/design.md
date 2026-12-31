# Design - 010 Orders partitioning (PoC)

## Context
`orders.orders` and `orders.order_items` are single tables (PK UUID). Access patterns:
- place/list/get/cancel by `id` (UUIDv7) and by `user_id + created_at`
- payment event listeners update by `orderId` (UUID only, from event)
- idempotency lookup by `idempotency_key`

## Decisions
- **Partition key**: `partition_date DATE NOT NULL`, UTC date derived from the order UUIDv7 timestamp (`Uuids.partitionDate(orderId)`). Stored explicitly to satisfy PostgreSQL partitioning (partition key must be part of PK/unique constraints) and to make routing deterministic.
- **Partitioning**: `RANGE (partition_date)` monthly partitions on both `orders` and `order_items` (`order_partition_date`).
- **PKs**: `orders` PK -> `(id, partition_date)`. `order_items` PK -> `(id, order_partition_date)`.
- **FK**: `order_items (order_id, order_partition_date)` -> `orders (id, partition_date)` ON DELETE CASCADE.
- **Uniqueness constraints**: PostgreSQL requires unique/PK constraints on partitioned tables to include the partition key. `idempotency_key` and `payment_intent_id` become `UNIQUE (..., partition_date)`. This preserves real global uniqueness because the key is bound to a single order whose partition_date is deterministic from its UUIDv7 id; application-level idempotency guard remains. Documented PoC trade-off.
- **JPA mapping**: `@IdClass` (not `@EmbeddedId`) to keep `getId()` API stable and minimize ripples. `OrderId { UUID id; LocalDate partitionDate; }`, `OrderItemId { UUID id; LocalDate orderPartitionDate; }`.
- **Lookup strategy**: for API/event lookups by UUID id only, derive partition date with `Uuids.partitionDateUtc(id)`. If id is not UUIDv7, fallback to cross-partition lookup by id (`WHERE id = :id`) marked as legacy fallback. This keeps external contracts unchanged (events/controllers still use UUID only).
- **Repository**: custom queries for composite-key-aware access (`findWithItemsByIdAndPartitionDate`, `findByIdAndPartitionDate`). Id-only convenience resolves partition date via UUIDv7. `findWithItemsByIdIn` keeps UUID-only signature (small page set; cross-partition scan acceptable) but query is explicit.
- **Flyway expand/contract**:
  1. create partitioned `orders_p` / `order_items_p` (+ monthly partitions covering existing data range and a rolling window)
  2. backfill from existing tables, computing `partition_date` from UUIDv7 (or `created_at::date` fallback)
  3. drop old FK/constraints, swap tables (rename)
  4. recreate indexes/constraints/FKs
  Migration is module-scoped (`db/migration/orders/V1__partition_orders.sql`) so Modulith Flyway manages it for the orders module. Root V1-V11 remain immutable.
- **No contract change**: OpenAPI path stays `/api/orders/{id}` (UUID). No frontend change.

## Risks / mitigations
- Global uniqueness on idempotency/payment_intent is partition-key-scoped at DB level -> mitigated by deterministic partition key + existing app guard.
- Legacy non-v7 IDs -> controlled fallback scan by id.
- Partition maintenance -> PoC creates needed partitions; production would add scheduled creation.

## Verification
- Unit tests for UUIDv7 partition-date extraction.
- Domain/repository/module/integration tests adapted for composite key.
- New integration test: insert routes to month partition + lookup by UUIDv7 uses partition key path.
- `pnpm verify` green.
