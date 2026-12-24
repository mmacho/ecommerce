---
name: archunit
description: Add or review ArchUnit rules for this backend. Use when changing module boundaries, package structure, controller/service/repository dependencies, or Lombok/JPA guardrails.
---

# ArchUnit (ShopStack)

## Where
- Rules: `apps/backend/src/test/java/com/shopstack/ArchUnitTests.java`
- Modulith verification: `ShopModularityTests.java`

## How to add a rule
1. Write a failing test/rule first (TDD).
2. Keep rule narrow and readable; include `because(...)`.
3. Prefer package/layer rules over brittle class-name rules unless intentional.
4. Run: `cd apps/backend && .\mvnw.cmd -ntp -Dtest=ArchUnitTests test`.

## Existing intent
- Domain does not depend on web.
- Web does not depend on domain internals directly (controllers -> services).
- Lombok dangerous annotations forbidden (see rule).

## Do not
- Do not disable or weaken rules to make build pass.
- Do not add broad exclusions; fix the design or add a justified narrow exception.
