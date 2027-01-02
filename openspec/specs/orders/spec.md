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

### Requirement: Order access does not leak existence (BOLA)
El acceso a pedidos de otro usuario DEBE responder 404 para no revelar existencia.
#### Scenario: Cross-user order read
- **WHEN** an authenticated user reads another user's order
- **THEN** API responds 404 (not 403)

#### Scenario: Cross-user cancel
- **WHEN** an authenticated user cancels another user's order
- **THEN** API responds 404 and order remains unchanged

### Requirement: Order cancel enforces preconditions and state
La cancelaciu00F3n de pedido DEBE exigir precondiciones de versiu00F3n y estado vu00E1lido.
#### Scenario: Missing/malformed/stale If-Match
- **WHEN** owner cancels with missing, malformed, or stale If-Match
- **THEN** API responds 428, 400, or 412 respectively

#### Scenario: Terminal state conflict
- **WHEN** owner cancels an already cancelled order with valid If-Match
- **THEN** API responds 409
