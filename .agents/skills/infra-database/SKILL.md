---
name: infra-database
description: Design and operate the database for this repo (PostgreSQL 17 + Neon, DBA best practices). Use when changing schemas/indexes/constraints/DDL/DML, Flyway SQL, EXPLAIN tuning, roles/ops, pooling, or extensions like pgvector/PostGIS/Timescale.
---

# PostgreSQL / Neon DBA (ShopStack) — 10/10 baseline

## Official references (source of truth)
- PostgreSQL docs: https://www.postgresql.org/docs/current/
- PostgreSQL indexes: https://www.postgresql.org/docs/current/indexes.html
- EXPLAIN: https://www.postgresql.org/docs/current/using-explain.html
- MVCC/concurrency: https://www.postgresql.org/docs/current/mvcc.html
- Schema/DDL: https://www.postgresql.org/docs/current/ddl.html
- Performance tips: https://www.postgresql.org/docs/current/performance-tips.html
- Flyway SQL migrations: https://documentation.red-gate.com/fd/migrations-184127470.html
- Neon docs (pooling/connection): https://neon.tech/docs/connect/connection-pooling
- Neon Postgres guidance (system skill): `neon-postgres` (use for Neon-specific connection, branching, autoscaling, compute, roles).

No official PostgreSQL "agent skill" package exists; use official docs above + this skill + `neon-postgres` system skill.

## Agentic tooling (this repo)
- **Postgres MCP (read-only) is configured** in `.codex/config.toml` (`@modelcontextprotocol/server-postgres`, readonly role `shopstack_readonly`, local DB). Use it for schema inspection/SELECT diagnostics; never run writes/DDL through MCP.
- **Neon MCP** is configured in `.codex/config.toml` (disabled by default, project-scoped) and can be enabled when needed. Prefer Neon MCP/CLI for Neon operations (branches, connection strings, compute).
- If MCP is unavailable, use `psql`/SQL read-only queries manually.

## Repo invariants (non-negotiable)
- PostgreSQL only (local: Docker `postgres:17-alpine`; prod: Neon). No H2. Tests use Testcontainers PostgreSQL.
- Schema owned by Flyway: `apps/backend/src/main/resources/db/migration/V*.sql`. Never edit applied migrations; add a new version.
- `spring.jpa.hibernate.ddl-auto=validate` — schema comes from Flyway, not Hibernate.
- No cross-module JPA relations; store foreign IDs and query through module APIs.
- Index every FK used in joins/filters and every column used by real dynamic filters/sorts.
- Money: `numeric(12,2)` (never float). Time: `timestamptz`. IDs: `uuid` (app generates UUIDv7).
- JPA auditing/versioning aligned with schema (`version`, `created_at/updated_at`, `created_by/updated_by`).

## Design checklist (new table/change)
- [ ] Naming: snake_case; constraints/indexes named (`pk_`, `fk_`, `uq_`, `ix_`, `ck_`).
- [ ] Columns: explicit type, nullability, default, `CHECK` for domain invariants where useful.
- [ ] PK/FK: FK declares `ON DELETE/UPDATE` intentionally; FK columns indexed.
- [ ] Docs: `COMMENT ON TABLE/COLUMN` for non-obvious meaning/status/units.
- [ ] Concurrency: `version` for contended aggregates; optimistic locking first.
- [ ] Query shape known (filters/sort/pagination) before adding indexes.
- [ ] Migration safe (expand/contract), rollback plan, tests.

## Types / modeling
- Prefer `text` + `CHECK`/length constraint only when domain requires; `varchar(n)` when limit is real.
- Use `uuid` for IDs, `numeric(p,s)` for money, `timestamptz` for instants, `boolean` for flags, `jsonb` only when schema is truly dynamic.
- Avoid premature JSONB for relational data; index JSONB with GIN (`jsonb_path_ops` for containment) only when queried.
- Enums/statuses: varchar constrained by app + optional DB CHECK; keep migration path simple.

## Indexing
- B-tree default. Create for FK, equality/range lookup, sort, and real filter columns.
- Composite index order follows query predicate/selectivity/sort (`WHERE a=? AND b=? ORDER BY created_at DESC` => consider `(a,b,created_at desc)` as needed).
- Partial index for hot subsets (`WHERE read = FALSE`). Unique index/constraint for business keys/idempotency.
- GIN for trigram/full-text/JSONB containment (`pg_trgm` already used for catalog search). GiST for ranges/geo.
- Do not add speculative indexes; justify with query + `EXPLAIN (ANALYZE, BUFFERS)`. Remove unused/duplicate indexes with evidence.

## Query & transaction safety
- Parameterized queries only (JPA/Specification/PreparedStatement). Never concatenate SQL/input.
- Select needed columns; paginate lists; avoid N+1 (`fetch join`/entity graph only when justified).
- Keep transactions short; no external calls inside DB tx.
- Locking: optimistic (`@Version`) by default; `FOR UPDATE` only narrow/ordered/short critical sections.
- Batch writes: use JDBC batching (`reWriteBatchedInserts=true` configured) and order inserts/updates.

## DDL / migration safety (Flyway)
- Additive first: add nullable/default-safe column -> backfill (batched/idempotent) -> constrain.
- Avoid destructive change in same release as dependent code. Drop only after code no longer reads/writes.
- Avoid long exclusive locks on hot tables; beware rewrites (type/default/table rewrite on big tables).
- `CREATE INDEX CONCURRENTLY` cannot run inside a transaction; only use with Flyway non-transactional migration strategy intentionally. Default to normal transactional migrations unless justified.
- Renames: expand/contract (add new, dual-write/read, migrate, drop old).
- One concern per migration; descriptive `V<seq>__<snake_case>.sql`.

## Neon / deployment specifics
- Prod DB is Neon (managed PostgreSQL). Use `sslmode=require` in production JDBC URL.
- Prefer Neon's **pooled** endpoint only when appropriate; for JDBC/Hikari long-lived app connections prefer direct endpoint or session-safe pooling. Do not assume transaction-pooling compatibility with server-prepared statements.
- Keep pool small on free tiers (`DB_POOL_SIZE`, Hikari `maximum-pool-size`); avoid exhausting Neon connection limits.
- Set sensible timeouts (`statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout`) via DB role/settings or Hikari init SQL.
- For schema changes, test in a Neon branch when available; Flyway runs at app startup.
- Backups/PITR/branch restore are Neon-managed; still verify restore/migration path.

## Operations / diagnostics
- Before tuning: `EXPLAIN (ANALYZE, BUFFERS, VERBOSE)` on representative data.
- Check `pg_stat_statements` (if enabled) for top queries; inspect seq scans, bloat/autovacuum, dead tuples, unused/duplicate indexes.
- Roles: least privilege. App role != owner/superuser. Read-only role for agents/MCP.
- Observability: set `application_name`; monitor connections, lock waits, slow queries, replication/storage (Neon console/metrics).

## Extensions (only when justified)
- **pg_trgm**: fuzzy search (already used).
- **pgvector**: embeddings (`vector`, HNSW/IVFFlat). Store dimensions/model/version; measure recall/latency.
- **PostGIS**: geo (`geography`/`geometry`, GiST, SRID consistent).
- **TimescaleDB**: append-heavy time-series (hypertables, retention, compression, continuous aggregates) — not default for OLTP.
- Enable via Flyway `CREATE EXTENSION IF NOT EXISTS ...` and document rationale (ADR/migration comment).

## Review output
State: schema impact, migration safety/lock risk, index/query impact, rollback/expand-contract plan, Neon/pooling impact, and tests (`pnpm verify` / module IT / Testcontainers) to run.
