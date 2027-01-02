# 016 — Behavior harness F2 (payments)

## Why
Payments is a critical money/state-transition flow. Existing module tests cover internals, but full-chain oracles for HTTP+security+versioning+BOLA/webhook auth need to be explicit.

## Scope
- GET/simulate payment intent: auth required, owner-only (BOLA -> 404), If-Match required on simulate (428/400/412).
- Webhook: invalid secret -> 403; valid webhook accepted.

## Out of scope
- Provider integration changes.
- New payment features.
