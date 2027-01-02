# 024 — Behavior harness F10 (catalog read/search negatives)

## Why
Catalog mutation contract is harnessed, but read/search negative contracts (unknown/malformed product id, invalid query params/field projection) were not covered by a real-chain oracle.

## Scope
- Add a real-chain integration oracle for catalog read/search endpoints.
- Assert unknown product id returns 404.
- Assert malformed product id returns 400.
- Assert invalid search query parameter type returns 400.
- Assert unknown/empty field projection returns 400.

## Out of scope
- Search relevance/ranking behavior.
- New catalog validation rules.
