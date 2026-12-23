---
name: jpa-specification-flyway
description: Build type-safe dynamic JPA queries and safe PostgreSQL migrations in this repo. Use when adding filters, repositories, indexes, schema changes or optimistic locking, and when reviewing SQL migrations.
---

# JPA Specifications + Flyway

## Dynamic filters

```java
public final class ProductSpecifications {
  private ProductSpecifications() {}

  public static Specification<Product> hasCategory(String slug) {
    return (root, query, cb) -> cb.equal(root.join("category").get("slug"), slug);
  }

  public static Specification<Product> inStock() {
    return (root, query, cb) -> cb.greaterThan(root.get("stock"), 0);
  }

  public static Specification<Product> allOf(List<Specification<Product>> specs) {
    return specs.stream().reduce(Specification::and)
        .orElseGet(() -> (root, query, cb) -> cb.conjunction());
  }
}
```

Rules:

- One small static method per predicate; compose in the service, never in the controller.
- `Specification` is typed; no string concatenation, no user input interpolated into JPQL.
- Repository: `extends JpaRepository<T, UUID>, JpaSpecificationExecutor<T>`.
- Combine only filters actually present; `cb.conjunction()` for "match all".
- Fetch to-one relations with `@EntityGraph` on the repository method to avoid N+1.
- Return a stable page envelope (`PageResponse`), never the raw entity at the HTTP edge.

## Optimistic locking

- `@Version long version` on aggregates that can be touched concurrently (stock, order status).
- `reserve()` checks the business invariant and throws a domain conflict.
- `flush()` inside the service so the lock exception surfaces there and maps to HTTP 409.
- Never retry inside the same failed transaction: the persistence context is broken.

## Flyway

- Files: `src/main/resources/db/migration/V<n>__<snake_case>.sql`. Immutable once applied.
- `spring.jpa.hibernate.ddl-auto=validate`; Hibernate must agree with the migration.
- Index from day one:
  - every foreign key used in joins/filters,
  - every column used in WHERE/ORDER BY of list endpoints,
  - GIN trigram indexes for `%search%` on text (`pg_trgm`).
- Constraints express invariants too: `CHECK (quantity > 0)`, `UNIQUE (cart_id, product_id)`.
- Enum-ish columns are `VARCHAR`; the Java enum owns the allowed values.
- No cross-module FKs when the modules are independent (e.g. `orders.payment_intent_id`).
- Test migrations against real PostgreSQL (Testcontainers), never H2.

## Checklist

```
[ ] Specifications composable and typed
[ ] filters validated (null/blank/min>max)
[ ] @EntityGraph where relations are mapped
[ ] migration additive, indexed, constrained
[ ] ddl-auto=validate green on a fresh container
[ ] concurrency path covered by a test
```
