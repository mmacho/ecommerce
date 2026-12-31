# Design

## Current state
- Single Flyway (`spring.flyway.locations=classpath:db/migration`), single history table `public.flyway_schema_history`.
- V1?V9 in `db/migration/` root, V10/V11 in `db/migration/__root/`.
- Schemas per module already exist (V10) and cross-module FKs removed (V11).

## Target (Spring Modulith 2.2.0)
Per https://docs.spring.io/spring-modulith/reference/runtime.html#module-aware-flyway-migrations:
- `spring.modulith.runtime.flyway-enabled=true` with `spring-modulith-runtime` on classpath.
- Root migrations: `db/migration/__root` using default `flyway_schema_history`.
- Module migrations: `db/migration/<moduleIdentifier>` using `flyway_schema_history_<moduleIdentifier>`, `baselineVersion=0`, `baselineOnMigrate=true`.
- Version numbers scoped to application module.

## Migration strategy
1. Move V1?V9 files into `db/migration/__root/` (same filenames/content). Root location becomes __root__ anyway; keeps full legacy chain in one place.
2. Keep V10/V11 in `__root__`.
3. Keep empty module folders for future module-scoped migrations.
4. Add `spring-modulith-runtime` dependency (runtime scope) and enable property.
5. Set `spring.flyway.locations` not needed (Modulith takes over) / keep compatible.

## Existing DB safety
- Global history table already contains V1?V11. After move, scripts live under __root__ which is the Modulith root location; checksum validation must pass (file content unchanged).
- Per-module history tables do not exist yet: Modulith creates them with baselineOnMigrate=true/baselineVersion=0, so existing schemas are accepted without rerun.
- Fresh DB: root runs V1?V11 in order; module folders empty => only baselines.

## Validation
- `pnpm verify` green (Testcontainers fresh DB).
- Smoke on Neon copy of real V1-V9 DB: run app/migrations path, confirm no data loss, confirm per-module history tables created/baselined, confirm root history unchanged.
