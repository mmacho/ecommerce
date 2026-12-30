# ADR 0016 - Schema-per-module database segregation (Spring Modulith)

- Estado: Aceptado
- Fecha: 2026-12-30
- Relacionado: openspec/changes/archive/2026-12-26-007-schema-per-module, V10__create_schemas_and_move_tables.sql, ADR-0012

## Contexto
ShopStack uses a modular monolith (Spring Modulith) but all tables lived in PostgreSQL `public` schema (V1-V9). Module ownership was enforced at Java/package level but not at DB schema level. Spring Modulith reference pattern (and sivalabs example) uses one DB schema per module plus an `events` schema for the event publication registry.

## Decisión
- Adopt one PostgreSQL schema per module: `identity`, `catalog`, `cart`, `orders`, `payments`, `notifications`, plus `events` for Modulith outbox.
- All JPA entities declare `@Table(name = "...", schema = "<module>")`.
- `event_publication` moves to `events` schema. Flyway remains the single DDL owner, consistent with ADR-0012. Because we use `spring-modulith-starter-jpa` (entity has no schema property), `spring.jpa.properties.hibernate.default_schema=events` is set so the Modulith JPA entity resolves to `events`; all ShopStack entities declare explicit `@Table(schema=...)` so they are unaffected.
- Existing DBs migrate via V10 (idempotent/safe): `CREATE SCHEMA IF NOT EXISTS` + `ALTER TABLE IF EXISTS public.<table> SET SCHEMA <schema>`. V1-V9 remain immutable.
- **Cross-module FKs removed (V11)**: `cart.carts.user_id -> identity.users`, `cart.cart_items.product_id -> catalog.products`, `orders.orders.user_id -> identity.users` are dropped. Intra-module FKs remain (`web_sessions->users`, `products->categories`, `order_items->orders`, `cart_items->carts`). Cross-module references are UUID columns validated by application/API (CatalogApi/auth principal), aligned with Modulith boundary rules.
- New Flyway migrations go in `db/migration/<module>/` (or `__root/` for cross-cutting). Legacy V1-V9 remain in root for history safety. Version numbers stay globally unique.
- `spring.modulith.runtime.flyway-enabled` is NOT enabled yet (legacy flat V1-V9 history). Standard Spring Boot Flyway remains the runner.

## Alternativas consideradas
- **Reorganize V1-V9 into module folders now**: rejected; breaks Flyway checksums/history in existing environments and violates immutability rule.
- **Enable `spring.modulith.runtime.flyway-enabled` now**: rejected for same reason; requires coherent per-module migration history. Follow-up when history is consolidated/greenfield.
- **Schema name `users` for identity**: rejected; module is `identity` and owns `web_sessions` too.
- **Keep cross-module FKs**: initially considered (PG preserves cross-schema FKs), but rejected as final state because it couples modules at DB level and weakens schema-per-module isolation. Replaced by V11 drop + application/API validation.
- **Let Modulith auto-init event schema**: rejected; conflicts with ADR-0012 single-source-of-truth (Flyway).

## Consecuencias
- (+) DB-level ownership aligns with Modulith module boundaries; clearer ops/debugging.
- (+) Safe rollout for existing Neon/Render/local DBs (no data loss, no history rewrite).
- (+) Future migrations have a clear module home.
- (-) Legacy V1-V9 remain flat in root (mixed structure until history is consolidated).
- (+) No cross-module DB FKs: module DB boundaries match Modulith code boundaries; extraction is easier.
- (-) Cross-module referential integrity is enforced in application/API, not DB (requires discipline/tests).
- (-) `spring.modulith.runtime.flyway-enabled` not used yet; Modulith-per-module Flyway orchestration deferred.

## Qué debe saber defender el estudiante
- Por qué no se reescribieron V1-V9 (checksum/historial Flyway, entornos con datos).
- Por qué `event_publication` sigue siendo owned por Flyway aunque el schema sea `events`.
- Qué preserva PostgreSQL al mover tablas entre schemas (datos, índices, constraints, FKs).
- Trade-off de FK cross-schema (integridad DB) vs aislamiento de m?dulo (sin FK cross-m?dulo, integridad en app/API).
- Por qu? V11 elimina FKs cross-m?dulo y cu?les se mantienen (intra-m?dulo).
