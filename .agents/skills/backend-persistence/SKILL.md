---
name: backend-persistence
description: Implement backend persistence in this repo (Spring Data JPA/Hibernate 7, Spring Boot 4, PostgreSQL). Use when adding/changing entities, repositories, Specifications, projections, pagination, fetch plans/EntityGraph, batching, optimistic locking, auditing, or fixing N+1/performance issues.
---

# Backend Persistence (Spring Data JPA + Hibernate + PostgreSQL)

## Scope / sources
- Spring Boot 4 / Spring Data JPA / Hibernate ORM 7 / PostgreSQL (repo stack). Follow official Spring Data JPA + Spring Boot + Hibernate ORM docs.
- Allowed exception for deep Hibernate guidance: https://vladmihalcea.com/tutorials/hibernate/

## Repo baseline (do not drift)
- DB owned by Flyway (`ddl-auto=validate`, `open-in-view=false`) - `application.yml`.
- Hikari + Postgres: `reWriteBatchedInserts=true` in JDBC URL.
- Hibernate perf config (`application.yml`): `default_batch_fetch_size=25`, `jdbc.batch_size=25`, `order_inserts=true`, `order_updates=true`, `jdbc.batch_versioned_data=true`, `query.in_clause_parameter_padding=true`, `query.fail_on_pagination_over_collection_fetch=true`, `jdbc.time_zone=UTC`.
- Auditing/locking base: `shared.domain.BaseEntity` (`@CreatedDate/@LastModifiedDate/@CreatedBy/@LastModifiedBy`, `@Version Long`) + `@EnableJpaAuditing` on `ShopApplication` + `shared.config.PersistenceConfig` (`AuditorAware<UUID>` falls back to `SystemActors.SYSTEM_USER_ID`).
- Metamodel: `hibernate-processor` generates `Product_`, `Category_`, etc. for typed Specifications.

## Non-negotiables
- Domain entities in module `internal/domain`; **never expose entities** in web/controller responses.
- Repositories: `JpaRepository<T, UUID>` + `JpaSpecificationExecutor<T>` when filtering. Keep one repo field named `repository`.
- IDs: UUIDv7 via `com.shopstack.shared.util.Uuids.v7()` (never `UUID.randomUUID()` for persisted IDs; no IDENTITY generator).
- **Schema-per-module**: every entity MUST declare `@Table(name = "...", schema = "<module>")`. Schema matches module name (`identity`, `catalog`, `cart`, `orders`, `payments`, `notifications`). `event_publication` is in `events` schema (Flyway-owned, not a JPA entity).
- No cross-module JPA relations. Store foreign UUIDs; query other modules via API.
- Transactions in application handlers/use cases (`@Transactional`; read-only for queries).
- Bean Validation on entities is **defense-in-depth** for simple structural invariants only (`@NotNull/@NotBlank/@Size/@Range` aligned with DDL); never replaces boundary validation (DTO/command + `@Valid`), domain invariants, or DB constraints. Keep DTO—entity—DDL aligned and map `ConstraintViolationException` to `ProblemDetail`.
- Use type-use container validation for elements: `List<@Valid Item> items` (not `@Valid List<Item> items`) to avoid HV000271 and keep cascaded validation explicit.
- No Lombok `@Data/@Value/@Builder/@AllArgsConstructor/@EqualsAndHashCode/@ToString` on entities (ArchUnit enforced).

## Fetching / N+1 (critical)
- Default to **LAZY**. JPA to-one defaults are EAGER: always declare `@ManyToOne(fetch = FetchType.LAZY, optional = ...)` / `@OneToOne(fetch = LAZY)`. (ArchUnit enforces to-one LAZY.)
- `@OneToMany` defaults LAZY; keep it LAZY. Do not use EAGER collections.
- Use `@EntityGraph(attributePaths = ...)` (or explicit fetch query) for the exact read shape needed. Name methods by intent (`findWithItemsById`, `findWithCategoryById`).
- Avoid N+1: never loop-load lazy relations. For read-only list endpoints prefer one shaped query.
- Do not fetch multiple bag collections in one query. Global `default_batch_fetch_size` mitigates remaining lazy loads; keep `@BatchSize` only as evidenced override (prefer global property).
- Keep OSIV off; access lazy data only inside tx.

## Pagination (safe)
- **Never** combine `Pageable` with collection join-fetch/collection `@EntityGraph` (cartesian product / in-memory pagination / failure). `fail_on_pagination_over_collection_fetch=true` is a guardrail.
- Safe pattern when page needs collection items (2 queries, same tx): (1) page IDs/rows without collection join, (2) fetch entities+collection by IDs with `@EntityGraph` (`...ByIdIn`), then map preserving page order.
- If list contract doesn't need children, return header DTO/projection only (1 query).
- Validate/sanitize sort/page inputs at boundary.

## Specifications / dynamic filters
- Use JPA static metamodel (`Product_`, `Category_`) - no string field names.
- One small predicate per method; compose with `allOf/and`; ignore null/blank inputs.
- No string-concatenated JPQL/SQL; no user input interpolated.
- Return DTO/page envelope, not entities.

## Batching (PostgreSQL)
- JDBC batching works because IDs are app-assigned UUIDv7 (no IDENTITY) and batching props are set.
- `jdbc.batch_size` + `order_inserts` + `order_updates` + `batch_versioned_data` reduce round trips; `reWriteBatchedInserts=true` optimizes Postgres inserts.
- For bulk inserts use chunked `saveAll` (or dedicated batching) and clear/flush by chunk when needed; avoid per-row flush patterns.
- `query.in_clause_parameter_padding` stabilizes IN-clause plans. Distinguish statement batching (`jdbc.batch_size`) from collection fetch batching (`default_batch_fetch_size`).

## Optimistic locking
- `@Version Long version` on contended aggregates (in `BaseEntity`; inherited by entities).
- Domain method enforces invariant (e.g. `reserve()`), service persists and may `flush()` so `OptimisticLockingFailureException` maps to HTTP 409.
- Never retry blindly inside the same failed transaction; let caller retry with fresh state when appropriate.
- Keep updates small/intentional; version bumps on every update.

## Auditing / BaseEntity
- Extend `BaseEntity` for persisted aggregates/entities needing audit+version: `createdAt/updatedAt/createdBy/updatedBy/version`.
- Auditing is Spring Data JPA auditing (`@EnableJpaAuditing` on `ShopApplication`, `AuditingEntityListener` on `BaseEntity`); do not set audit fields manually.
- `AuditorAware` resolves current JWT user, else `SYSTEM_USER_ID` (system/background). `jdbc.time_zone=UTC`.
- Treat audit columns as immutable where configured (`created_*` updatable=false).

## Projections / read models
- For read-only endpoints, prefer DTO/record mapping; use interface/DTO projections when they reduce load materially.
- Use entities when business rules/updates require aggregate behavior.

## Equals/hashCode / entity hygiene
- Do not add Lombok equals/hashCode. Default identity is acceptable unless entity is used in Sets/detached contexts; if needed, use a stable business key (never mutable/generated-at-persist id hacks).
- No lazy relations in `toString`/equals/hashCode. Enums as `@Enumerated(EnumType.STRING)`.

## Testing / diagnostics
- `@DataJpaTest` for queries/specifications/pagination; real PostgreSQL via Testcontainers (no H2).
- `@ApplicationModuleTest` for module use cases touching persistence.
- Assert behavior + edge cases (not found/conflict/invalid/empty/idempotent). For pagination+items, assert ordering and item loading.
- Diagnose N+1 with Hibernate SQL/statistics or datasource-proxy in focused tests when changing fetch shape.
- Keep fixtures deterministic (`Uuids`/fixed UUIDs).

## Anti-patterns
- EAGER to-one/to-many; OSIV enabled; entities returned by controllers.
- Collection `@EntityGraph` + `Pageable`; multiple bag fetches.
- String-built JPQL; magic field-name strings (use metamodel).
- `save()` in loop for bulk without batching/chunking; IDENTITY ids when batching inserts matters.
- Swallowing `OptimisticLockingFailureException` / blind retry in same tx.
- Cross-module `@ManyToOne` to another module's entity/table model object.
- Missing `schema` in `@Table` (breaks schema-per-module convention).

## Checklist
- [ ] entity in `internal/domain`, DTO/record at edge
- [ ] UUIDv7 id, extends `BaseEntity` when audit/version needed
- [ ] `@Table(name=..., schema="<module>")` set
- [ ] to-one LAZY; no EAGER; fetch shape explicit (`@EntityGraph`/query)
- [ ] pagination safe (no collection join-fetch + page)
- [ ] Specification typed (metamodel), no string-concat queries
- [ ] tx boundary correct (`readOnly` for reads), no OSIV reliance
- [ ] optimistic lock/conflict mapped (409) where relevant
- [ ] Testcontainers (no H2) covers happy path + edge/N+1-risk shape

## References
- Spring Data JPA: https://docs.spring.io/spring-data/jpa/reference/
- Spring Boot data/JPA properties: https://docs.spring.io/spring-boot/appendix/application-properties/index.html
- Hibernate ORM user guide (fetching/batching/locking): https://docs.hibernate.org/orm/current/userguide/html_single/
- Vlad Mihalcea (Hibernate, allowed exception): https://vladmihalcea.com/tutorials/hibernate/
