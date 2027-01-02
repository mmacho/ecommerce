# Spec delta — auth/session behavior harness (F1 next)

## ADDED Requirements

### Requirement: Auth/session critical flow has an independent behavior oracle
Authentication/session endpoints MUST have explicit positive/negative oracles executed through the real security filter chain and persistence.

#### Scenario: Protected endpoint without credentials
- **WHEN** a client calls a protected endpoint without JWT/session credentials
- **THEN** the API responds 401 ProblemDetail

#### Scenario: Invalid credentials are rejected
- **WHEN** a client submits invalid login credentials
- **THEN** the API responds 401
- **AND** no authenticated session/token side effect is created

#### Scenario: Auth/session read path is safe under concurrency
- **WHEN** parallel requests use the same valid session/JWT context
- **THEN** requests succeed without optimistic-lock conflicts caused by auth read-path mutations
- **AND** regression tests cover the real stack (SpringBootTest + MockMvc/Testcontainers)
