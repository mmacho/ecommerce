# Backend Agent Guide (Spring Modulith)

Read the root `AGENTS.md` first. This file adds backend-specific constraints.

## Module layout

Every business module lives under `com.shopstack.<module>` and follows the same shape:

```text
<module>/
  package-info.java            # @ApplicationModule(allowedDependencies = ...)
  api/                         # @NamedInterface("api")    -> public contracts + records
    package-info.java
  events/                      # @NamedInterface("events") -> immutable domain events
    package-info.java
  internal/
    domain/                    # entities, value objects, specifications, repositories
    application/
      <usecase>/               # one package per use case: Command|Query + *CommandHandler/*QueryHandler + domain-named use case (+ local mapper)
      <SharedResponse>.java    # shared application DTOs only when reused across use cases
      <SharedMapper>.java      # shared mapper/collaborator only when reused across use cases
    web/
      <usecase>/               # controller + request DTO for that use case
    listener/                  # inbound event listeners (adapter only, no business logic)
    mcp/                       # inbound MCP adapters (adapter only, no business logic)
    config/                    # module config/properties/beans/seeding
```

- `shared` is an `OPEN_MODULE` (errors, web helpers, security principal). Restricted modules must still declare it in `allowedDependencies`.
- The module root package is the module API surface by default; keep it empty except `package-info.java`.
- Cross-module access goes only through `api/` or `events/`. Never import another module's `internal` package.
- Inbound adapters (`web/`, `listener/`, `mcp/`, and `api/` implementations) stay `internal`, contain no business logic, and delegate to `*CommandHandler` / `*QueryHandler`.
- **Minimum visibility**: internal web controllers are package-private (ArchUnit-enforced); keep `@WebMvcTest` slices in the same package as the controller. Repositories may stay public when shared across `internal.domain` and `internal.application` packages. Keep `public` only for module API/event contracts or types required public by framework/wiring.
- Keep API path strings centralized in `com.shopstack.shared.web.ApiPaths` (or a module constant) when reused.

## Golden path

1. Add/adjust entity + repository in `internal/domain` (Flyway migration for every schema change).
2. Add a command use case in `internal/application/<usecase>/`: `*Command` record + `*CommandHandler` orchestrator + domain-named use case (e.g. `PlaceOrder`).
3. Add a query use case in `internal/application/<usecase>/`: `*Query` record + `*QueryHandler` orchestrator + domain-named use case (e.g. `GetOrder`).
4. Add controller in `internal/web/<usecase>/`; map HTTP -> command/query and return DTO/record (never JPA entity).
5. Expose a public contract in `api/` only when another module needs it.
6. Publish domain events from `events/`; react with `@ApplicationModuleListener` listeners.
7. Add tests: unit for handlers/use cases/domain, module slice/integration when behavior crosses persistence, security, events, or HTTP.

## Use case rules (SOLID / guard clauses)

- Auth/BFF/OIDC/session/CSRF flows are business use cases too. Do not add generic *Service buckets in internal.application; use *Command/*Query + *CommandHandler/*QueryHandler (+ domain-named use case). Technical protocol/HTTP collaborators are allowed only with explicit names like *Client/*Gateway/*Adapter.

- One business use case = one clear entry point (`handle(...)`) and one responsibility. Name by intent (`CreateProduct`, `RegisterUser`, `PlaceOrder`), not generic service buckets.
- Handlers always receive a command/query record: `handle(@Valid XxxCommand command)` / `handle(@Valid XxxQuery query)`. No loose primitive params.
- Guard clauses first: validate preconditions/invariants early and fail fast with `ApiException`/domain exception. No pyramid `if/else`; keep the happy path linear.
- **Handler = orchestrator** (`@Component`, `@Validated`): validates input shape, coordinates collaborators, delegates to the use case. No business rules, no `@Transactional`.
- **Use case = business logic** (`@Service`, domain name: `ProductCreator`, `CartItemAdder`): owns business rules and transaction boundary (`@Transactional` / `@Transactional(readOnly = true)`) when needed.
- **Listener = inbound event adapter** (`internal/listener/`, `@ApplicationModuleListener`): no business logic; translates event -> command/query and calls a handler. Idempotency/business rules live in domain/use case.
- DIP: depend on injected collaborators/ports (`ProductFinder`, repositories, gateways). No static service locators.
- Repository field naming: for a single repository use `private final XxxRepository repository;`.
- Keep mappings explicit; prefer manual mappers until complexity justifies MapStruct.
- No entity leaks across layers: web receives request DTOs, application returns response DTOs/records, entities stay inside domain/application internals.

## Web / contract rules

- Controllers use `ResponseEntity<T>` when status/headers/`Location` matter (especially `201 Created` with `Location`); body is always a DTO/record.
- Validate at boundaries: request DTOs and command/query records carry Bean Validation constraints; controllers use `@Valid` on request bodies; command/query handlers are `@Validated` and validate `handle(@Valid ...)`.
- Entity Bean Validation is defense-in-depth only (aligned with DDL). It never replaces boundary/domain/DB constraints. `ConstraintViolationException` must map to `ProblemDetail`.
- For versioned resources, mutations (PUT/PATCH/DELETE and POST commands mutating an existing versioned resource, e.g. cancel/simulate/mark-read/change-qty/remove-item) require `If-Match`.
  - Web parses ETag with `Etags.parseIfMatch` and passes `expectedVersion` to command/use case.
  - Use case enforces stale-version guard.
  - Missing precondition -> `428 Precondition Required` (`ApiException.PreconditionRequired`).
  - Malformed/wrong ETag form -> `400 Bad Request`.
  - Stale version / mismatch / optimistic-lock race -> `412 Precondition Failed` (`ApiException.PreconditionFailed` or optimistic-lock mapping).
  - `409 Conflict` is reserved for business conflicts (state/stock/idempotency business rules), not version races.
- GETs/mutations on versioned resources expose `ETag`; a DTO `version` field may be included only when it mirrors the same aggregate version source.

## Spring Modulith specifics

- Publish events with `ApplicationEventPublisher#publishEvent` inside the transaction that changes state.
- The JPA event publication registry stores publications in `event_publication` (outbox). Flyway owns the schema.
- Listeners use `@ApplicationModuleListener` (async + new transaction) and **must be idempotent**: check aggregate state before applying side effects.
- Never call another module's listener directly. Never depend on an event producer's internals.
- Cycles are forbidden. `ShopModularityTests` runs `ApplicationModules.verify()` on every build.

## Persistence specifics

- PostgreSQL + Flyway only; `spring.jpa.hibernate.ddl-auto=validate`.
- **Schema-per-module**: one DB schema per module (`identity`, `catalog`, `cart`, `orders`, `payments`, `notifications`) plus `events` for Modulith outbox. Every entity MUST declare `@Table(name = "...", schema = "<module>")`.
- Applied migrations are immutable: add a new versioned migration instead of editing an applied one. New migrations go in `db/migration/<module>/` (module-scoped, per-module history) or `__root/` (cross-cutting/root history). Legacy V1?V11 live in `__root/` (content unchanged). `spring.modulith.runtime.flyway-enabled=true` manages root/module Flyway locations.
- Index every FK used in joins/filters and every column used by dynamic filters.
- Dynamic filters use typed `Specification<T>` composition. No SQL/JPQL string concatenation from user input.
- Stock and order state transitions rely on `@Version` optimistic locking. Never blind-retry inside the same transaction.
- Do not create JPA relations across modules; store foreign IDs and query through the owning module API.
- New IDs use UUIDv7 (`com.shopstack.shared.util.Uuids.v7()`), not `UUID.randomUUID()`.
- Entities extend `BaseEntity` (audit fields + `@Version`); JPA auditing owns timestamps/actor. No manual `@PrePersist/@PreUpdate` for those fields.

## Security specifics

- Default deny: endpoints are authenticated unless explicitly allowlisted. Keep the public surface minimal (`/api/auth/**`, health, OpenAPI/Swagger, read-only catalog GETs, payment webhook as currently designed).
- Treat MCP (`/mcp`, `/mcp/**`) as sensitive: disabled by default and authenticated when enabled.
- Use method security / ownership checks for user-scoped resources; admin-only operations must be explicit.
- **BOLA/IDOR (no existence oracle):** when a resource is scoped to a user, look it up by id **and** owner (or check ownership after load) and return **404 Not Found** for both "missing" and "belongs to another user" (same message). Do **not** return 403 for cross-user resource IDs; 403 is for role/permission denials (e.g. admin-only, invalid webhook secret), not for hiding/confirming another user's resource. Add tests: other user's id => 404 and no mutation/state leak.
- Do not leak security-sensitive internals in errors/logs. Problem details are safe and correlation-ID traceable.
- Auth/session read paths must be read-only (`@Transactional(readOnly = true)`) and must not mutate versioned entities per request. Any new auth mechanism (cookie/session filter, OIDC, token exchange) needs real integration coverage (`@SpringBootTest` + `@AutoConfigureMockMvc` + Testcontainers) through the full filter chain, plus a parallel-request regression test when DB is involved. Mocked unit tests are not sufficient.

## Configuration

- Use typed `@ConfigurationProperties` records (`@Validated`, `@DefaultValue` as needed) instead of ad-hoc `@Value` sprawl.
- Enable scanning/registration explicitly (`@ConfigurationPropertiesScan` on app or `@EnableConfigurationProperties` per module config) following existing project pattern.
- Do not commit secrets; bind secrets from environment variables.
- Local dev: `application.yml` imports optional `file:.env[.properties]` from the working directory. Copy `apps/backend/.env.example` to `apps/backend/.env.properties` for local overrides; keep it uncommitted.

## Testing

- TDD: red -> green -> refactor. Do not weaken or skip tests.
- `ShopModularityTests` is mandatory and must never be disabled.
- Use `@MockitoExtension` for fast unit tests of handlers/use cases/domain collaborators.
- Use `@ApplicationModuleTest` for module slices (real PostgreSQL via Testcontainers, not H2).
- Full flows use `@SpringBootTest(webEnvironment = RANDOM_PORT)` against real PostgreSQL Testcontainers and assert through HTTP.
- Spring Boot 4 test slices use the current annotations (`@WebMvcTest`, `@MockitoBean` when replacing a bean in a slice). Do not introduce deprecated Boot 3 test APIs.
- Use Awaitility for async event effects. Never `Thread.sleep`.
- Integration tests that must run under Failsafe use the `*IT` naming convention.
- Keep tests deterministic and signal-rich: `@DisplayName`, AssertJ, no `System.out/err`, no `var` in Java tests where forbidden by harness.

## Error handling

- Throw `ApiException` subtypes for expected business/HTTP errors: `NotFound`, `BadRequest`, `Conflict`, `Forbidden`, `Unauthorized`, `TooManyRequests`, `PreconditionRequired`, `PreconditionFailed`.
- `GlobalExceptionHandler` maps errors to RFC 9457 `ProblemDetail` with stable code/title and correlation id.
- Never leak stack traces or internal exception messages to clients.

## Code style

- No fully-qualified class names inline in code/annotations when an import keeps it clear. Use FQCN only to resolve a real name collision.
- No `System.out` / `System.err` / `printStackTrace` in production code; use SLF4J.
- Keep code and naming use-case oriented and explicit; avoid generic "service/support/util" buckets unless justified by real reuse.