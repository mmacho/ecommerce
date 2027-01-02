# Spec delta â€” payments behavior harness (F2)

## ADDED Requirements

### Requirement: Payment simulation enforces ownership and optimistic preconditions
Simulating a payment MUST require authentication, resource ownership (or admin), and a valid If-Match version.

#### Scenario: Missing If-Match
- **WHEN** an authenticated owner simulates a payment without If-Match
- **THEN** API responds 428

#### Scenario: Malformed/stale If-Match
- **WHEN** If-Match is malformed or stale
- **THEN** API responds 400 or 412 respectively
- **AND** payment state is unchanged

#### Scenario: Cross-user access (BOLA)
- **WHEN** another authenticated user GETs or simulates a payment they do not own
- **THEN** API responds 404 (no existence oracle)

### Requirement: Webhook secret is enforced
El webhook de pagos DEBE rechazar llamadas con secreto invu00E1lido.
#### Scenario: Invalid webhook secret
- **WHEN** webhook is called with an invalid secret
- **THEN** API responds 403
- **AND** payment state is unchanged

