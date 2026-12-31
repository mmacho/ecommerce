---
name: backend-db-migrations
description: Create and review Flyway SQL migrations for this repo (Flyway Community + Spring Boot 4 + PostgreSQL). Use when adding/changing tables, columns, indexes, constraints, backfills, or planning safe schema rollout/rollback (forward-fix).
---

# DB Migrations (Flyway Community / PostgreSQL)

## Repo baseline (ground truth)
- Legacy (immutable): V1?V11 live in `apps/backend/src/main/resources/db/migration/__root/` (global root Flyway history, default `flyway_schema_history`). Content unchanged; V1?V9 were moved from root for Modulith root location.
- New migrations: place in module folder or `__root/` under `apps/backend/src/main/resources/db/migration/`.
  - `__root/` for cross-cutting migrations (schemas/extensions/outbox moves). Root uses default `flyway_schema_history`.
  - `<module>/` for module-owned tables (`identity`, `catalog`, `cart`, `orders`, `payments`, `notifications`). Module folders use per-module history (`flyway_schema_history_<module>`, Modulith baseline v0).
- Naming: `V<n>__<snake_case>.sql`. Root/legacy chain keeps globally unique versions. Module-scoped migrations use versions scoped to that module (Modulith convention).
- Spring Boot config: `spring.flyway.enabled: true` + `spring.modulith.runtime.flyway-enabled: true` (Modulith manages root=`__root__` and module locations).
- JPA: `spring.jpa.hibernate.ddl-auto=validate` must stay green.
- Deps: `spring-boot-starter-flyway` + `flyway-database-postgresql` (`apps/backend/pom.xml`).
- PostgreSQL only; validate against real Postgres/Testcontainers (no H2).

## Schema-per-module convention
- One DB schema per module: `identity`, `catalog`, `cart`, `orders`, `payments`, `notifications`; plus `events` for Modulith outbox.
- New tables MUST be created in the owning module schema (`CREATE TABLE <schema>.<table> ...` or `SET search_path TO <schema>` within the migration).
- New entities MUST declare `@Table(name = "...", schema = "<module>")`.
- Do not create cross-module JPA relations. **No cross-module/cross-schema FKs** (V11 removed legacy ones); only intra-module FKs allowed. Cross-module references = plain UUID columns validated by application/API/events. If you think a cross-module FK is needed, write an ADR first.
- `event_publication` lives in `events` schema and is owned by Flyway (single source of truth). `spring.modulith.events.jdbc.schema=events`; do not enable Modulith JDBC schema initialization.

## Flyway rules (official, Community-safe)
- Use **versioned SQL migrations** (`V`) by default. Naming: `V<version>__<description>.sql` (prefix `V`, separator `__`, `.sql` suffix). Version must be unique globally; migrations apply in version order.
- **Immutable once applied.** Flyway stores checksum + execution in `flyway_schema_history`; editing an applied `V__` breaks validation/startup. Create a new version instead.
- `migrate` is idempotent at DB level (applies only pending migrations). Do not rely on app-side/manual prod edits.
- **No Flyway undo** in Community. Plan **forward-fix** or **expand/contract** (and app rollback compatibility), not down migrations.
- Do not add repeatable (`R__`), Java/script migrations, callbacks, or baseline tricks unless explicitly required; keep default `V__` SQL flow.
- Do not move/rename already-applied migrations (breaks history/checksums).

## PostgreSQL-safe rollout
- Prefer additive, small migrations (one concern per migration): add column/table/index -> backfill -> constrain/enforce -> remove old (separate deploys when needed).
- **Transactional DDL:** Flyway runs each SQL migration in a transaction by default; PostgreSQL supports transactional DDL, so failed DDL usually rolls back.
- **Non-transactional footgun:** `CREATE INDEX CONCURRENTLY` / `DROP INDEX CONCURRENTLY` / `REINDEX CONCURRENTLY` **cannot run inside a transaction**. Put them in their own migration and disable transaction via script config file next to the SQL: `V<n>__name.sql.conf` with `executeInTransaction=false`. Keep that migration isolated (single concern/statement set), idempotent-operationally, and never mix with transactional DDL. On failure there is **no automatic rollback**; `CONCURRENTLY` may leave an `INVALID` index — clean up manually (e.g. `DROP INDEX CONCURRENTLY IF EXISTS ...`) in a follow-up migration, then recreate.
- Hot-table safety: avoid long locks/rewrites. Use `SET lock_timeout`/`SET statement_timeout` when appropriate; add constraints as `NOT VALID` then `VALIDATE CONSTRAINT` in a follow-up migration; prefer nullable/additive columns first.
- Backfills: keep bounded; avoid one huge long-running transaction on hot tables. For large data moves, use chunked SQL carefully or an application/job backfill with an idempotent marker; never hide schema drift with `IF NOT EXISTS` unless explicitly justified.
- Destructive drops/renames only after code no longer reads/writes (expand/contract).
- Never use `flyway clean` on non-ephemeral DBs. Use `flyway repair` only with full understanding of checksum/history effects.

## Schema quality
- Name constraints/indexes explicitly: `pk_`, `fk_`, `uq_`, `ix_`, `ck_`.
- Index every FK used in joins/filters and columns used by `WHERE`/`ORDER BY`.
- Add `NOT NULL`/`UNIQUE`/`CHECK`/defaults for invariants.
- Use `timestamptz`, `uuid`, `numeric(...)` for money.
- Add `COMMENT ON TABLE/COLUMN` for new/changed tables and columns (business meaning, units, status values, nullability semantics). Do not leave schema changes undocumented.

## Workflow
1. Pick next global version (`V{max+1}__<snake_case>.sql`) and place it in the owning module folder (`__root/` only for cross-cutting).
2. Write schema-qualified SQL + (only if needed) `.sql.conf` for non-transactional statements.
3. Update JPA/entity/queries to match (`@Table(schema = "...")`); keep `ddl-auto=validate` passing.
4. Validate on fresh DB: `cd apps/backend && .\mvnw.cmd -ntp test` (or narrow module/IT) — Flyway runs on startup against Testcontainers/Postgres.
5. Confirm no applied migration was edited.

## Checklist
- [ ] `V{n+1}__name.sql` unique globally, additive, immutable, in correct module folder
- [ ] schema-qualified DDL (`<schema>.<table>`) and entity `@Table(schema=...)` aligned
- [ ] lock/transaction safe (CONCURRENTLY isolated + `executeInTransaction=false` when used)
- [ ] indexes/constraints/comments/invariants covered
- [ ] backfill safe (bounded/chunked or app job) + forward-fix plan
- [ ] fresh-container Flyway + `ddl-auto=validate` green

## References (official)
- Flyway versioned migrations: https://documentation.red-gate.com/fd/versioned-migrations-273973333.html
- Flyway migrations (discovery/history/transactions/script config): https://documentation.red-gate.com/fd/migrations-271585107.html
- Spring Boot SQL/Flyway initialization: https://docs.spring.io/spring-boot/reference/data/sql.html
