# catalog-read Specification

## Purpose

TBD - created by archiving change 2027-01-02-024-behavior-harness-catalog-read. Update Purpose after archive.

## Requirements

### Requirement: Catalog read/search rejects invalid requests with stable errors
La lectura/b?squeda de cat?logo DEBE rechazar solicitudes inv?lidas con errores HTTP estables.
#### Scenario: Unknown product id
- **WHEN** a client requests a product id that does not exist
- **THEN** API responds 404

#### Scenario: Malformed product id
- **WHEN** a client requests a product with a malformed UUID id
- **THEN** API responds 400

#### Scenario: Invalid query parameter type
- **WHEN** a client searches products with a query parameter of invalid type (e.g. non-numeric `minPrice`)
- **THEN** API responds 400

#### Scenario: Unknown or empty field projection
- **WHEN** a client requests products with an unknown `fields` value or an empty `fields` selection
- **THEN** API responds 400
