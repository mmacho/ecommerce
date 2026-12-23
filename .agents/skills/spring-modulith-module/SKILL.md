---
name: spring-modulith-module
description: Create or change a Spring Modulith module in this backend following strict boundaries. Use when adding a module, endpoint, domain event, listener, or cross-module dependency, and when writing @ApplicationModuleTest or ApplicationModules.verify tests.
---

# Spring Modulith module

## Canonical tree

```
com.shopstack.<module>/
  package-info.java        @ApplicationModule(allowedDependencies = {...})
  api/
    package-info.java      @NamedInterface("api")
    <Module>Api.java       interface + nested records (contract only)
  events/
    package-info.java      @NamedInterface("events")
    <Something>Event.java  immutable record, self-contained payload
  internal/
    domain/                entities, value objects, specifications, repositories
    service/               use cases (@Transactional)
    web/                   controllers + DTO records
    config/                security, seeders, module configuration
```

The module's root package is API by default: keep it empty except `package-info.java`.

## Boundary rules

- Another module may import only `api` and `events` types (declared as named interfaces).
- `internal` is private. No exceptions, not even "just a repository".
- Every restricted module lists its dependencies explicitly:
  `@ApplicationModule(allowedDependencies = {"catalog :: api", "payments :: events", "shared"})`.
- No JPA entity relationships across modules: store the foreign id (`UUID orderId`) and query via
  the other module's API.
- The dependency graph must stay acyclic. `ApplicationModules.verify()` enforces it.

## Events + outbox

```java
// producer, inside the state-changing transaction
events.publishEvent(new OrderCreatedEvent(order.getId(), userId, email, total, lines, Instant.now()));

// consumer, another module
@ApplicationModuleListener
public void onOrderCreated(OrderCreatedEvent event) {
  if (alreadyProcessed(event.orderId())) return;   // idempotent
  // ... side effect
}
```

- `@ApplicationModuleListener` = async + REQUIRES_NEW transaction, so it needs `@EnableAsync`.
- The event publication registry (JPA starter) persists events in `event_publication` inside the
  producer transaction: at-least-once delivery. Consumers must be idempotent.
- Event payloads are serialized to JSON: primitives, records, lists. No entities, no lazy proxies.
- Do not call a listener manually.

## Testing

```java
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class CatalogModuleTests {
  @Autowired CatalogService catalog;
  // ...
}
```

- `ApplicationModules.of(ShopApplication.class).verify()` is mandatory.
- Real PostgreSQL via Testcontainers, Flyway applied, no H2.
- Assert async effects with Awaitility, not sleeps.

## Checklist

```
[ ] package-info with allowedDependencies
[ ] api/events named interfaces, internal/ hidden
[ ] controller -> service -> repository, DTOs only at the edge
[ ] Flyway migration + indexes for new tables/columns
[ ] domain event published in the same transaction
[ ] listener idempotent
[ ] module test with Testcontainers
[ ] ApplicationModules.verify() green
```
