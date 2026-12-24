---
name: testing
description: Write and maintain tests for this repo. Use when adding/changing backend or frontend behavior; choosing JUnit/Mockito/Testcontainers/Modulith/WebMvcTest/DataJpaTest/Playwright; or fixing flaky tests.
---

# Testing (ShopStack)

## Default pyramid
- **Unit (fast):** JUnit 5 + AssertJ + Mockito. No Spring context. Use for domain rules/services.
- **Slice:** `@WebMvcTest` (+ MockMvc, security/imports as needed) for controller validation/mapping; `@DataJpaTest` for JPA queries/specs.
- **Module/integration:** `@ApplicationModuleTest` / `@SpringBootTest` with real PostgreSQL Testcontainers (shared config). Never H2.
- **E2E:** Playwright for critical flows only.

## Rules
- TDD: red test -> green -> refactor.
- Do not skip/disable tests or weaken assertions.
- Async events: Awaitility; never `Thread.sleep`.
- Use deterministic data/names; no random ports/IDs in assertions.
- Assert behavior/contract, not implementation details.

## Commands
`cd apps/backend && .\mvnw.cmd -ntp -Dtest=MyTest test` (narrow)
`pnpm verify` (full gate)

## Checklist
`[ ] covers happy + edge/error path  [ ] real Postgres for persistence  [ ] no flakes  [ ] gate green`
