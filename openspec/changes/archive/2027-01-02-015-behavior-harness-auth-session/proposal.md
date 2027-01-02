# 015 — Behavior harness F1 (auth/session)

## Why
Close F1 behavior harness for auth/session with an independent real-chain oracle for protected access and session-cookie validation.

## Scope
- `/api/auth/me` rejects missing/invalid/expired session cookie (401).
- Valid session cookie authenticates.
- Parallel same-session requests do not cause optimistic-lock errors (read path safe).

## Out of scope
- OIDC IdP credential validation itself (external).
- New auth features.
