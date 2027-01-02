# Spec delta — auth/session behavior harness (F1)

## ADDED Requirements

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
