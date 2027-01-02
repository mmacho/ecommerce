# 021 — Behavior harness F7 (order creation contract)

## Why
Order creation is a critical business flow. Happy path/idempotent replay and some cancel/BOLA cases were already harnessed, but real-chain negative contract oracles for creation (auth/header/validation, unknown product, stock conflict, idempotency-key ownership conflict) were missing.

## Scope
- Add a real-chain integration oracle for `POST /api/orders`.
- Assert unauthenticated creation is rejected (401).
- Assert missing `Idempotency-Key` and invalid payloads are rejected (400).
- Assert unknown product returns 404 and insufficient stock returns 409.
- Assert same `Idempotency-Key` reused by a different user returns 409.

## Out of scope
- Order/payment saga state transitions (already covered).
- New order business rules.
