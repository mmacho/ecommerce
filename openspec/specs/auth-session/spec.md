# auth-session Specification

## Purpose

TBD - created by archiving change 2027-01-02-014-behavior-harness-cart-checkout. Update Purpose after archive.

## Requirements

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

### Requirement: Protected auth endpoint rejects missing or invalid session credentials
The authenticated profile endpoint MUST reject requests without valid session credentials.

#### Scenario: Invalid session cookie
- **WHEN** a client calls `/api/auth/me` with an invalid session cookie
- **THEN** the API responds 401

#### Scenario: Expired session cookie
- **WHEN** a client calls `/api/auth/me` with an expired session cookie
- **THEN** the API responds 401

### Requirement: Session read path is concurrency-safe
Parallel authenticated requests using the same valid session cookie MUST not fail due to optimistic locking on session read.

#### Scenario: Parallel same-session requests
- **WHEN** multiple parallel requests call `/api/auth/me` with the same valid session cookie
- **THEN** all responses are 200 with the authenticated profile
