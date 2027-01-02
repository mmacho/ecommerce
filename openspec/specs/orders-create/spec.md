# orders-create Specification

## Purpose

TBD - created by archiving change 2027-01-02-021-behavior-harness-orders-create-contract. Update Purpose after archive.

## Requirements

### Requirement: Order creation enforces authentication and request contract
La creaci?n de pedido DEBE exigir autenticaci?n y un contrato de request v?lido (incluida `Idempotency-Key`).
#### Scenario: Unauthenticated create
- **WHEN** a client creates an order without credentials
- **THEN** API responds 401

#### Scenario: Missing idempotency key or invalid payload
- **WHEN** an authenticated user creates an order without `Idempotency-Key` or with an invalid payload (empty items / invalid quantity)
- **THEN** API responds 400

### Requirement: Order creation enforces business conflicts
La creaci?n de pedido DEBE rechazar conflictos de negocio con c?digos HTTP estables.
#### Scenario: Unknown product
- **WHEN** an authenticated user creates an order for a product that does not exist
- **THEN** API responds 404

#### Scenario: Insufficient stock
- **WHEN** an authenticated user creates an order for a quantity greater than available stock
- **THEN** API responds 409

#### Scenario: Idempotency key reused by another user
- **WHEN** a different authenticated user creates an order with an `Idempotency-Key` already used by another user
- **THEN** API responds 409 and the original order is not exposed/overwritten
