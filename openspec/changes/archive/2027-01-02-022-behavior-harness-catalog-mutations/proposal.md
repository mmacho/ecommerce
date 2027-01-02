# 022 — Behavior harness F8 (catalog mutation contract)

## Why
Admin RBAC and versioned update preconditions for catalog mutations are already harnessed, but real-chain functional contract errors (validation, unknown category, duplicate slug, unknown product update) were not explicitly covered.

## Scope
- Add a real-chain integration oracle for catalog admin mutations (`POST/PUT /api/products`).
- Assert invalid payload -> 400.
- Assert unknown category -> 404.
- Assert duplicate slug on create -> 409.
- Assert update unknown product -> 404.

## Out of scope
- RBAC/role matrix (covered by F5).
- New catalog business rules.
