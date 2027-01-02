# 023 — Behavior harness F9 (orders list scoping)

## Why
Order detail/cancel BOLA and creation contract are harnessed, but `GET /api/orders` (list) lacked an explicit real-chain oracle proving authentication and owner scoping (a user must not see another user's orders).

## Scope
- Add a real-chain integration oracle for `GET /api/orders`.
- Assert unauthenticated list is rejected (401).
- Assert an authenticated user sees only their own orders (other user's order IDs absent).

## Out of scope
- Pagination/sorting contract details beyond default response shape.
- New order business rules.
