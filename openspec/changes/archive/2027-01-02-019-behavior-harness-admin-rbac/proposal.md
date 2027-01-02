# 019 — Behavior harness F5 (admin RBAC for catalog mutations)

## Why
Catalog mutations are admin-only critical operations. There was no real-chain (HTTP + JWT + DB) behavior oracle proving role denial vs authenticated admin access through the full security stack.

## Scope
- Add a real-chain integration oracle for admin-only catalog mutations (`POST /api/products`, `PUT /api/products/{id}`).
- Assert unauthenticated -> 401 and authenticated non-admin (`USER`) -> 403 (role/permission denial).
- Assert authenticated `ADMIN` can create and update products (happy path).
- Assert admin update still enforces optimistic preconditions (`If-Match` missing/stale -> 428/412).

## Out of scope
- New admin endpoints or RBAC model changes.
- Catalog business rule changes.
