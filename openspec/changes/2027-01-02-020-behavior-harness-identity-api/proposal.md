# 020 — Behavior harness F6 (identity API /me contract)

## Why
The identity API exposes the authenticated user profile (`GET /api/auth/me`). BFF session-cookie auth is already harnessed, but the JWT bearer `/me` contract and its real-chain negative matrix were not covered by a dedicated HTTP+DB behavior oracle.

## Scope
- Add a real-chain integration oracle for `GET /api/auth/me`.
- Assert happy path: valid JWT returns 200 with the authenticated user's id/email/name/role.
- Assert negatives: missing token and invalid token return 401.

## Out of scope
- BFF OIDC browser login/callback flow (already harnessed separately).
- New identity endpoints or auth model changes.
