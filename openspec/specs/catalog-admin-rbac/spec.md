# catalog-admin-rbac Specification

## Purpose

TBD - created by archiving change 2027-01-02-019-behavior-harness-admin-rbac. Update Purpose after archive.

## Requirements

### Requirement: Admin-only catalog mutations enforce role-based access control
Las mutaciones de cat?logo solo-admin DEBEN exigir autenticaci?n y rol `ADMIN`.
#### Scenario: Unauthenticated mutation is rejected
- **WHEN** an unauthenticated client creates or updates a product
- **THEN** API responds 401

#### Scenario: Non-admin authenticated user is forbidden
- **WHEN** an authenticated user with role `USER` creates or updates a product
- **THEN** API responds 403 (role/permission denial)

#### Scenario: Admin can mutate catalog products
- **WHEN** an authenticated user with role `ADMIN` creates or updates a product with a valid request
- **THEN** API performs the mutation and responds 201 (create) or 200 (update)

### Requirement: Admin product update remains versioned
La actualizaci?n admin de producto DEBE exigir `If-Match` v?lido y rechazar versiones ausentes/obsoletas.
#### Scenario: Admin update missing/stale If-Match
- **WHEN** an admin updates a product with missing or stale `If-Match`
- **THEN** API responds 428 or 412 respectively and the product is not mutated by the rejected request
