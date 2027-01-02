# Spec delta — orders BOLA + cancel behavior harness (F3)

## ADDED Requirements

### Requirement: Order access does not leak existence (BOLA)
#### Scenario: Cross-user order read
- **WHEN** an authenticated user reads another user's order
- **THEN** API responds 404 (not 403)

#### Scenario: Cross-user cancel
- **WHEN** an authenticated user cancels another user's order
- **THEN** API responds 404 and order remains unchanged

### Requirement: Order cancel enforces preconditions and state
#### Scenario: Missing/malformed/stale If-Match
- **WHEN** owner cancels with missing, malformed, or stale If-Match
- **THEN** API responds 428, 400, or 412 respectively

#### Scenario: Terminal state conflict
- **WHEN** owner cancels an already cancelled order with valid If-Match
- **THEN** API responds 409
