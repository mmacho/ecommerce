# identity-api Specification

## Purpose

TBD - created by archiving change 2027-01-02-020-behavior-harness-identity-api. Update Purpose after archive.

## Requirements

### Requirement: Current-user endpoint requires valid authentication
El endpoint `GET /api/auth/me` DEBE rechazar solicitudes sin credenciales o con token inv?lido.
#### Scenario: Missing token
- **WHEN** a client calls `GET /api/auth/me` without credentials
- **THEN** API responds 401

#### Scenario: Invalid token
- **WHEN** a client calls `GET /api/auth/me` with an invalid bearer token
- **THEN** API responds 401

### Requirement: Current-user endpoint returns authenticated profile
El endpoint `GET /api/auth/me` DEBE devolver el perfil del usuario autenticado cuando el JWT es v?lido.
#### Scenario: Valid JWT
- **WHEN** an authenticated user calls `GET /api/auth/me` with a valid JWT
- **THEN** API responds 200 with the token's user id, email, displayName, and role
