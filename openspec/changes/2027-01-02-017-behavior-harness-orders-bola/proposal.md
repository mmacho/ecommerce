# 017 — Behavior harness F3 (orders BOLA + cancel preconditions)

## Why
Orders are a critical flow. The code enforced 404 for cross-user access, but the integration oracle allowed 403/404, weakening the no-existence-oracle rule.

## Scope
- Tighten cross-user order access oracle to 404 only.
- Add cancel negative matrix: cross-user 404, missing/malformed/stale If-Match 428/400/412, terminal-state cancel 409.

## Out of scope
- Order business rule changes.
