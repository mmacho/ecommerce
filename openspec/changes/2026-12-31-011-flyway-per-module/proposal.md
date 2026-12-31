# 011 ? Flyway per-module (Spring Modulith)

## Intent
Move ShopStack to Spring Modulith module-aware Flyway migrations so each module owns its migration history (schema-per-module + history-per-module), while keeping existing environments safe.

## Scope
- Enable `spring.modulith.runtime.flyway-enabled`.
- Add `spring-modulith-runtime` dependency.
- Move legacy root migrations (V1?V9) into `db/migration/__root__` alongside V10/V11 so the Modulith root Flyway location owns the global legacy chain.
- Keep module folders (`db/migration/<module>/`) for module-owned migrations going forward.
- Configure baseline behavior compatible with existing DBs (per-module history tables baseline at version 0 by Modulith).

## Non-goals
- No rewrite of applied migrations.
- No data reshuffle.
- No module extraction/deploy independence yet.

## Decisions
- **Root (`__root__`) keeps legacy global chain V1?V11** in the default `flyway_schema_history` table. This preserves fresh-DB bootstrap and existing-DB history.
- **Per-module folders own future migrations** (`db/migration/<module>/V1__*.sql` scoped per module) with per-module history tables `flyway_schema_history_<module>`.
- Existing DBs: already-applied V1?V11 remain in global history; per-module histories are baselined by Modulith (`baselineOnMigrate=true`, `baselineVersion=0`).
- Fresh DBs: root runs V1?V11; module baselines apply with no module scripts yet.

## Risks
- Flyway location/history mismatch on existing DBs if not validated. Mitigated by smoke on Neon copy.
- Moving V1-V9 files changes source location; Flyway ignore-missing defaults must hold.

## Status
proposed
