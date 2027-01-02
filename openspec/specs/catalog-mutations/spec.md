# catalog-mutations Specification

## Purpose

TBD - created by archiving change 2027-01-02-022-behavior-harness-catalog-mutations. Update Purpose after archive.

## Requirements

### Requirement: Catalog create enforces validation and business constraints
La creaci?n de producto DEBE validar el payload y rechazar categor?a inexistente o slug duplicado.
#### Scenario: Invalid create payload
- **WHEN** an admin creates a product with an invalid payload
- **THEN** API responds 400

#### Scenario: Unknown category on create
- **WHEN** an admin creates a product referencing a category that does not exist
- **THEN** API responds 404

#### Scenario: Duplicate slug on create
- **WHEN** an admin creates a product with a slug that already exists
- **THEN** API responds 409

### Requirement: Catalog update enforces validation and resource existence
La actualizaci?n de producto DEBE validar el payload y rechazar recursos/categor?as inexistentes sin mutar estado.
#### Scenario: Invalid update payload
- **WHEN** an admin updates a product with an invalid payload and valid If-Match
- **THEN** API responds 400

#### Scenario: Unknown product on update
- **WHEN** an admin updates a product id that does not exist with valid If-Match
- **THEN** API responds 404

#### Scenario: Unknown category on update
- **WHEN** an admin updates an existing product referencing a category that does not exist with valid If-Match
- **THEN** API responds 404 and the product remains unchanged
