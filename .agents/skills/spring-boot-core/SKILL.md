---
name: spring-boot-core
description: Apply Spring Boot 4.2 / Java 25 conventions in this repo. Use when adding config, controllers/services, DTOs, error handling, actuator, profiles, or build/runtime wiring.
---

# Spring Boot Core (ShopStack)

## Stack
- Java 25, Spring Boot 4.2.x, Maven wrapper, Spring Modulith.

## Conventions
- Controllers thin: HTTP mapping/validation only; business logic in services.
- DTOs as Java records; never expose JPA entities.
- Errors via `ApiException` + `GlobalExceptionHandler` -> RFC 9457 `ProblemDetail`.
- Transactions in services (`@Transactional` / `readOnly`).
- Config via properties/classes; no secrets in repo. Profiles explicit (`local`, `test`).
- Logging with SLF4J; no `System.out/err`, no `printStackTrace`.

## When adding endpoint
controller DTO/validation -> service use case -> repository/domain -> tests -> OpenAPI drift check.

## Checklist
`[ ] record DTO  [ ] validation  [ ] ProblemDetail  [ ] service tx  [ ] no console output  [ ] pnpm verify`
