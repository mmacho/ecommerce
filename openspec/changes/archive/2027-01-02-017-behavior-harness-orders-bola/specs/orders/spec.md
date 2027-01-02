# Spec delta â€” orders BOLA + cancel behavior harness (F3)

## ADDED Requirements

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

