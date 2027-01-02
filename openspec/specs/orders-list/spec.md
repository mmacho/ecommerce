# orders-list Specification

## Purpose

TBD - created by archiving change 2027-01-02-023-behavior-harness-orders-list. Update Purpose after archive.

## Requirements

### Requirement: Orders list enforces authentication and owner scoping
El listado de pedidos DEBE exigir autenticaci?n y devolver solo pedidos del usuario autenticado.
#### Scenario: Unauthenticated list
- **WHEN** a client lists orders without credentials
- **THEN** API responds 401

#### Scenario: User sees only own orders
- **WHEN** two different users each have orders and one user lists orders
- **THEN** API responds 200 with a page containing only that user's orders
- **AND** no order belonging to the other user is present
