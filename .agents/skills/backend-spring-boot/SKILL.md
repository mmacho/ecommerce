---
name: backend-spring-boot
description: Implement Spring Boot 4.2/Java 25 backend code in this repo. Use when adding controllers, handlers/use cases, DTOs, config, validation, ProblemDetail errors, actuator/runtime wiring, or Spring MVC integration.
---

# Spring Boot Core (ShopStack)

## Baseline (official + repo)
- Spring Boot 4.2 / Spring Framework 7 / Spring Modulith. Follow official Spring Boot reference first; this skill adds ShopStack conventions.
- Official refs: https://docs.spring.io/spring-boot/reference/using/structuring-your-code.html , https://docs.spring.io/spring-boot/reference/using/spring-beans-and-dependency-injection.html , https://docs.spring.io/spring-boot/reference/features/external-config.html , https://docs.spring.io/spring-boot/reference/testing/index.html , https://docs.spring.io/spring-framework/reference/core/beans/java/configuration-annotation.html
- Agentic guardrail (from spring-projects/spring-boot AGENTS): treat security-sensitive changes (secrets, auth bypass, Actuator/exposure, SSRF/injection, DoS/resource exhaustion) as stop-and-escalate; never leak secrets.

## Architecture & stereotypes (non-negotiable)
- Root package + `@SpringBootApplication` main class (`ShopApplication`). Feature/domain structure enforced with Spring Modulith; respect module `api/events/internal` boundaries.
- Controllers are thin adapters (`@RestController`, web package): HTTP mapping, auth principal extraction, validation, `If-Match` parsing, DTO mapping, status/headers. No business logic.
- Application flow: `web request DTO -> command/query record -> *CommandHandler/*QueryHandler -> domain-named use case -> repository/domain`.
- **Handler** = orchestrator: `@Component`, `@Validated`, `handle(@Valid Command/Query command)`. No business rules, no `@Transactional`.
- **Use case** = business logic: `@Service`, domain name (`ProductCreator`, not `*UseCase` suffix), owns tx (`@Transactional` / `@Transactional(readOnly = true)`).
- **Listener** = inbound adapter: `@ApplicationModuleListener`/component in `internal.listener`, idempotent, delegates to handler. No business logic.
- Auth/BFF/OIDC/session/CSRF flows are business use cases too: use command/query + handler; no generic `*Service` bucket in `internal.application`. Technical collaborators only as `*Client/*Gateway/*Adapter`.
- DIP: constructor injection only. Dependencies `final`; no field/setter injection; no `@Autowired` on fields.

## Web / API contract
- DTOs are Java `record`s; never expose JPA entities.
- Return `ResponseEntity<T>` when status/headers matter (`201 Created` + `Location`, ETag, 204). Body is DTO/record.
- Versioned mutations (PUT/PATCH/DELETE and POST commands mutating existing versioned state) require `If-Match`; parse with `Etags.parseIfMatch` and pass `expectedVersion` to command/use case. Expose `ETag` on GET/mutation responses.
- Status semantics: 400 malformed/validation, 401 unauth, 403 forbidden, 404 missing, 409 business conflict, 412 stale precondition/optimistic-lock race, 428 missing precondition. Use `ApiException` subclasses.
- Centralize paths in `shared.web.ApiPaths`. Keep OpenAPI annotations accurate; regenerate contract when API changes.

## Validation & errors
- Validate at boundaries: Bean Validation on request DTOs and command/query records; controller validates request bodies (`@Valid`); handler validates command/query.
- Entity Bean Validation is defense-in-depth only (simple invariants aligned with DDL), never a substitute for boundary/domain/DB constraints.
- Errors go through `ApiException` + `GlobalExceptionHandler` => RFC 9457 `ProblemDetail` with stable `code`, `correlationId`, and field errors when applicable. Do not leak stack traces/internals.

## Configuration & beans
- Prefer `@ConfigurationProperties` (record/constructor binding) for grouped config; add `@Validated`/`@DefaultValue` as needed. Use `@Value` only for an isolated unavoidable single property.
- `@Configuration(proxyBeanMethods = false)` by default; only drop `false` when real inter-`@Bean` method proxying is required.
- No secrets in code/repo; use env/secret manager. Keep profiles explicit (`local`, `test`).
- Keep config minimal and explicit; avoid static mutable state.

## Observability / runtime
- SLF4J only (`@Slf4j`); no `System.out/err`, no `printStackTrace`.
- Keep correlation id/MDC in errors/log context. Actuator exposure minimal (health/public probes only unless justified).

## Testing (Spring Boot slices)
- Pick the narrowest slice: unit test handler/use case (Mockito/AssertJ), `@WebMvcTest` for controller+validation+ProblemDetail, Modulith/module slice or `@SpringBootTest` Testcontainers for flows.
- Use Spring Boot 4 test support (`@MockitoBean` where appropriate); no H2 when PostgreSQL behavior matters.
- When contract changes: update tests, regenerate `openapi.json` + frontend schema, run drift check.

## Anti-patterns
- Field/setter injection, business logic in controller/listener/config, entities in API, raw `@Value` sprawl for grouped config, swallowing exceptions, leaking internals, skipping tx boundary in use case.

## Checklist
`[ ] constructor injection/final deps  [ ] thin controller  [ ] handler @Validated + @Valid command/query  [ ] use case tx  [ ] DTO record/no entity leak  [ ] config props/proxyBeanMethods=false  [ ] ProblemDetail+code+correlationId  [ ] If-Match/ETag when versioned  [ ] OpenAPI+tests updated  [ ] pnpm verify`
