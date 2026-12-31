---
name: backend-modular-architecture
description: Design and enforce modular backend architecture in this repo (Spring Modulith + ArchUnit). Use when adding modules, boundaries, APIs/events, listeners, module verification tests, or guarding package/layer/dependency rules.
---

# Modular Architecture (Spring Modulith + ArchUnit)

## Repo baseline
- Spring Modulith 2 (Spring Boot 4): `spring-modulith-starter-*` + `spring-modulith-starter-test` (`apps/backend/pom.xml`).
- ArchUnit JUnit 5 (`archunit-junit5`).
- Verification tests: `ShopModularityTests` (`ApplicationModules.of(ShopApplication.class).verify()` + docs) and `ArchUnitTests` (`@AnalyzeClasses(packages = "com.shopstack")`).

## Canonical module shape

```
com.shopstack.<module>/
  package-info.java        @ApplicationModule(allowedDependencies = {...}) + @NullMarked
  api/                     (optional) named interface "api"
    package-info.java      @NamedInterface("api")
    <Module>Api.java       interface + DTO records (contract only)
  events/                  (optional) named interface "events"
    package-info.java      @NamedInterface("events")
    <Something>Event.java  immutable record, self-contained payload
  internal/
    domain/                entities, VOs, specifications, repositories
    application/
      <usecase>/           Command|Query + *Handler + domain-named use case (+ local mapper)
      <Shared>.java        shared response/mapper/collaborator only when reused across use cases
    web/
      <usecase>/           controller + request DTO
    listener/              inbound event listeners (no business logic)
    mcp/                   inbound MCP adapters (no business logic)
    config/                security, seeders, module configuration
```

- Keep module root package empty except `package-info.java` (root is the module's unnamed API by default).
- `shared` is the only OPEN module (`@ApplicationModule(type = ApplicationModule.Type.OPEN)`); keep it small/stable.

## Boundary rules (Spring Modulith)
- Another module may depend only on exposed API: module root (unnamed) and/or explicitly named interfaces (`api`, `events`) as declared/allowed.
- `internal/**` is private. No cross-module imports of internals (not even repositories).
- Minimum visibility: internal web controllers are package-private (ArchUnit-enforced); place `@WebMvcTest` in the same package as the controller. Repositories may remain public when shared across internal packages; keep `public` only for module API/events or required framework/wiring.
- Declare `allowedDependencies` explicitly on restricted modules and keep them current (e.g. `"catalog :: api"`, `"payments :: events"`, `"shared"`). Use named-interface form when depending on a named interface.
- No JPA entity relationships across modules; store foreign IDs (`UUID`) and query via the other module's API.
- No cycles. `ApplicationModules.verify()` is the source of truth.
- New module => add `package-info.java` with `@ApplicationModule` (+ `@NullMarked`) and only required named interfaces.

## Events + outbox (Spring Modulith)
- Publish domain events via `ApplicationEventPublisher` inside the state-changing transaction.
- Consumers use `@ApplicationModuleListener` (async + transaction) and must be **idempotent**.
- `@EnableAsync` is required (see `ShopApplication`).
- Event payloads: primitives/records/lists only; no entities/lazy proxies.
- Listeners are inbound adapters: translate event -> command/query/handler call; no business logic.
- Event publication registry schema is owned by Flyway (V3 created it; V10 moved it to `events` schema); keep one source of truth (no Modulith JDBC schema auto-init). Changes require a new Flyway migration.
- Schema-per-module: each module owns a DB schema (`identity/catalog/cart/orders/payments/notifications`) plus `events` for outbox. Entities declare `@Table(name=..., schema="<module>")`; new Flyway migrations go in `db/migration/<module>/` (`__root/` for cross-cutting). Legacy V1-V9 remain in root (immutable history).

```java
// producer (inside transaction)
events.publishEvent(new OrderCreatedEvent(order.getId(), userId, email, total, lines, Instant.now()));

// consumer (other module, internal/listener)
@ApplicationModuleListener
public void onOrderCreated(OrderCreatedEvent event) {
  handler.handle(new NotifyUserCommand(...));
}
```

## Testing
- `ShopModularityTests`: pure structural guardrail (`ApplicationModules.verify()` + expected modules/dependencies + event ownership). No side effects; do not disable.
- `ShopModuleDocumentationTest`: generates living docs (PlantUML/components/canvases/aggregating doc) separately from the guardrail.
- Module slice: `@ApplicationModuleTest` with real PostgreSQL/Testcontainers, no H2. Default bootstrap is `STANDALONE`; use `DIRECT_DEPENDENCIES`/`ALL_DEPENDENCIES` only when behavior requires real collaborators.
- **One module = several slices when it grows**: split by capability/use case (e.g. `CatalogSearchModuleIT`, `CatalogProductModuleIT`, `CatalogStockModuleIT`), not one giant `*ModuleIT`. Each slice covers happy path + corner/edge cases.
- Typical setup: `@Import({TestcontainersConfiguration.class, ModuleTestAuditConfig.class})` + `@ActiveProfiles("test")`.
  - `ModuleTestAuditConfig`: provides `AuditorAware` for `BaseEntity` auditing when `PersistenceConfig` is not loaded by the slice.
  - Mock cross-module ports with `@MockitoBean` (e.g. `CatalogApi`, `PaymentApi`); never depend on other modules' internals.
  - Required properties via `@TestPropertySource` (imported, no FQCN), e.g. webhook secret. When mocking `JavaMailSender` in a slice, disable mail health (`management.health.mail.enabled=false`).
  - STANDALONE FK fixtures: if the slice writes rows with FK to other modules/tables (users/products), insert minimal deterministic rows via `JdbcTemplate`/`@Sql`; don't load other modules just for fixtures.
- For async event flows prefer `Scenario` (`@SpringBootTest`/module test + `@EnableScenarios`, `spring-modulith-starter-test`) to publish/stimulate and wait for state change; use Awaitility only when `Scenario` doesn't fit. Never `Thread.sleep`.

```java
@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
class CatalogProductModuleIT { /* inject handlers/use cases; assert behavior + edges */ }
```

## ArchUnit rules (enforcement)
- Location: `apps/backend/src/test/java/com/shopstack/ArchUnitTests.java`.
- Rules are `@ArchTest static final ArchRule ...` with `@AnalyzeClasses(packages = "com.shopstack")`.
- Add rules TDD-first; keep narrow/readable; always include `because(...)`.
- Do not weaken/remove rules or add broad exclusions; fix design or add a justified narrow exception.

Current enforced intents:
- `..internal.domain..` must not depend on `..internal.web..`.
- `..internal.web..` must not depend on `..internal.domain..`.
- Forbidden Lombok annotations: `@Data/@Value/@Builder/@AllArgsConstructor/@EqualsAndHashCode/@ToString`.

Useful command: `cd apps/backend && .\mvnw.cmd -ntp -Dtest=ArchUnitTests test`

## Checklist
- [ ] `package-info.java` (`@ApplicationModule`, explicit `allowedDependencies` when restricted, `@NullMarked`)
- [ ] `api`/`events` named interfaces only when needed; `internal/**` not referenced cross-module
- [ ] controller/listener/mcp -> handler -> domain-named use case -> repository/domain
- [ ] DTOs/records at edges; no entity leak; no cross-module JPA relations
- [ ] event published in same transaction; listener idempotent
- [ ] module slices `@ApplicationModuleTest` por capacidad (happy path + corner/edge cases), Postgres real; async con Awaitility
- [ ] `ShopModularityTests` + `ArchUnitTests` green

## References (official)
- Spring Modulith fundamentals: https://docs.spring.io/spring-modulith/reference/fundamentals.html
- Verifying structure: https://docs.spring.io/spring-modulith/reference/verification.html
- Application events: https://docs.spring.io/spring-modulith/reference/events.html
- Testing modules: https://docs.spring.io/spring-modulith/reference/testing.html
- ArchUnit user guide: https://www.archunit.org/userguide/html/000_Index.html
