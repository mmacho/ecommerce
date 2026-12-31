# orders Specification

## Purpose

Pedidos particionados por mes usando `partition_date` derivada de UUIDv7, para mantener lookups eficientes y mantenimiento por rango temporal.

## Requirements

### Requirement: Monthly partitioning by UUIDv7-derived date
Orders MUST be range-partitioned by month using a partition date derived from the UUIDv7 order id.

#### Scenario: Order lookup uses partition key
- **WHEN** a client requests an order by UUIDv7 id
- **THEN** the system derives the partition date from the UUIDv7 and queries by `(id, partition_date)`

### Requirement: Composite key consistency
Order items MUST reference orders using the composite key `(order_id, order_partition_date)`.

#### Scenario: Order item FK matches partition
- **WHEN** an order item is stored
- **THEN** its `order_partition_date` matches the parent order partition date
