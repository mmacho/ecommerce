# Backend Agent Guide (Spring Modulith)

Read the root `AGENTS.md` first. This file adds backend-specific constraints.

## Module layout

Every business module lives under `com.shopstack.<module>` and follows the same shape:

```
<module>/
  package-info.java            # @ApplicationModule(allowedDependencies = ...)
  api/                         # @NamedInterface("api")  -> public contracts + records
    package-info.java
  events/                      # @NamedInterface("events") -> immutable domain events
    package-info.java
  internal/
    domain/                    # entities, value objects, specifications, repositories
    service/                   # use cases; @Transactional lives here
    web/                       # controllers + request/response records
    config/                    # security, seeding, module-specific configuration
```

- `shared` is an OPEN module (errors, web helpers, security principal). It still must be listed in
  `allowedDependencies` of restricted modules.
- The root package of a module is its API surface by default; keep it empty except `package-info`.
- Controllers are HTTP adapters and stay `internal`: they are not a Java API for other modules.

## Golden path

1. Entity + repository in `internal/domain` (Flyway migration for every schema change).
2. Service in `internal/service` (`@Transactional` on writes, `readOnly` at class level).
3. Controller in `internal/web` returning records.
4. Public contract in `api/` only if another module needs it.
5. Domain event in `events/` + `@ApplicationModuleListener` for reactions.
6. Tests: module slice with Testcontainers, and/or the integration flow.

## Spring Modulith specifics

- Publish events with `ApplicationEventPublisher#publishEvent` inside the transaction that
  changes state. The JPA event publication registry stores them in `event_publication` (outbox).
- Listeners use `@ApplicationModuleListener` (async + new transaction) and **must be
  idempotent**: check the aggregate state before applying side effects.
- Never call another module's listener directly. Never depend on an event producer's internals.
- Cycles are forbidden. `ShopModularityTests` runs `ApplicationModules.verify()` on every build.

## Persistence specifics

- PostgreSQL + Flyway only; `spring.jpa.hibernate.ddl-auto=validate`.
- Index every FK used in joins/filters and every column used by dynamic filters.
- Dynamic filters: typed `Specification<Product>` methods composed in the service. No string
  concatenation, no JPQL built from user input.
- Stock and order state transitions rely on `@Version` optimistic locking. Map lock failures to
  409, never retry blindly inside the same transaction.
- Do not create JPA relations across modules; store the foreign id and query through the API.

## Testing

- `ShopModularityTests` is mandatory and must never be disabled.
- `@ApplicationModuleTest` for module slices (real PostgreSQL via Testcontainers).
- Full flows: `@SpringBootTest(webEnvironment = RANDOM_PORT)` against a shared PostgreSQL
  container, asserting through HTTP.
- Use Awaitility for async event effects. Never `Thread.sleep` in production or test code.
- No H2: PostgreSQL-specific SQL (pg_trgm, partial indexes, timestamptz) is part of the truth.

## Error handling

Throw `ApiException.{NotFound, Conflict, BadRequest, Forbidden, TooManyRequests}`; the
`GlobalExceptionHandler` maps them to RFC 9457 `ProblemDetail` with a correlation id. Never leak
stack traces or internal messages to clients.
