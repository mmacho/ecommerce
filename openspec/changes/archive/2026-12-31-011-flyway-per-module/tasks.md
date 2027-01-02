# Tasks

## 1. OpenSpec / design
- [x] Create change proposal/design/tasks/spec.

## 2. Implementation
- [x] Add `spring-modulith-runtime` dependency.
- [x] Enable `spring.modulith.runtime.flyway-enabled=true`.
- [x] Move V1?V9 migration files to `db/migration/__root/` (content unchanged).
- [x] Keep V10/V11 in `__root/`; keep module folders for future migrations.
- [x] Adjust agentic docs/skills (db-migrations/modulith notes) for per-module history.

## 3. Verification
- [x] `pnpm verify` passes (fresh DB via Testcontainers).
- [x] Smoke on Neon copy (existing V1?V9 data): migration/bootstrap safe, per-module history tables present, counts unchanged. (confirmado por usuario, 2027-01-02)
- [x] Confirm `flyway_schema_history` root still contains V1?V11 and module history tables exist. (confirmado por usuario, 2027-01-02)

## 4. Closure
- [x] Update tasks/spec status, PR, CI green. (PR #39 mergeado; confirmado por usuario, 2027-01-02)
