---
name: backend-testing
description: Choose and write backend tests in this repo (Spring Boot 4.2, JUnit 5, Mockito, AssertJ, Spring Test, Testcontainers, Spring Modulith). Use when adding/changing backend behavior, selecting test slice, writing unit/slice/module/integration tests, test data (Object Mother), or fixing flaky tests.
---

# Backend Testing (ShopStack) - 10/10 baseline

## Official references (source of truth)
- Spring Boot testing: https://docs.spring.io/spring-boot/reference/testing/index.html
- Spring Boot test slices / auto-config: https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html
- Spring Framework testing: https://docs.spring.io/spring-framework/reference/testing.html
- Spring Security testing: https://docs.spring.io/spring-security/reference/servlet/test/index.html
- Spring Modulith testing: https://docs.spring.io/spring-modulith/reference/testing.html
- JUnit 5 User Guide: https://docs.junit.org/current/user-guide/
- Mockito: https://site.mockito.org/
- AssertJ: https://assertj.github.io/doc/
- Testcontainers Java: https://java.testcontainers.org/

Agentic note: no official Spring "agent skill" package is assumed; use the official docs above plus repo AGENTS/skills as authoritative context.

## Stack reality (this repo)
- Spring Boot 4.2 / Spring Framework 7: modular test starters (`spring-boot-starter-test`, `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`) and slice packages under `org.springframework.boot.*.test.autoconfigure`.
- Mockito bean replacement uses `@MockitoBean` (Spring Boot). Do **not** introduce deprecated `@MockBean`.
- Real PostgreSQL via Testcontainers (`TestcontainersConfiguration`, `@ServiceConnection`, static shared container). **No H2**.
- Spring Modulith 2 module slices (`@ApplicationModuleTest`) + `Scenario` for async event flows.
- ArchUnit/Modulith tests are part of the gate (`ShopModularityTests`, `ArchUnitTests`).

## Slice decision matrix (smallest slice that gives confidence)

| Case | Slice | Notes |
| --- | --- | --- |
| Pure domain/service rule | Unit (JUnit 5 + Mockito/AssertJ), no Spring | Fast, deterministic |
| Controller/validation/JSON/ProblemDetail/status/headers | `@WebMvcTest` | Mock handlers/collaborators; do not load full context |
| JPA query / Specification / mapping / constraint | `@DataJpaTest` | Real PostgreSQL Testcontainers; import `TestcontainersConfiguration`; never replace with embedded DB |
| Module integration (boundaries/events) | `@ApplicationModuleTest` | Spring Modulith; real DB; verify application contract |
| Cross-module flow, real security, full wiring, HTTP E2E | `@SpringBootTest(webEnvironment = RANDOM_PORT)` | Extend `BaseIT`; Testcontainers |

Do not use `@SpringBootTest` by default. For UI E2E use `qa-e2e` (Playwright); for frontend unit tests use `frontend-unit-testing`.

## TDD + coverage
- TDD: **red -> green -> refactor**. Write a failing test first, do the minimum to go green, refactor with the gate green.
- For each use case/capability cover: **happy path** + relevant **corner/edge cases** (not found, forbidden, conflict/invalid state, idempotency/replay, invalid input, empty/no data, business rule, concurrency/versioning when applicable).
- Name tests by behavior (`createsX`, `rejectsWhen...`, `returnsEmptyWhen...`). Do not chase metrics with low-value tests.

## Base classes / infra
- `BaseIT`: full-context RANDOM_PORT (`@SpringBootTest` + `@Import(TestcontainersConfiguration.class)` + `@ActiveProfiles("test")`), exposes `baseUrl()`/`httpClient()`.
- `TestcontainersConfiguration`: `@TestConfiguration(proxyBeanMethods = false)`, static shared `PostgreSQLContainer` + `@ServiceConnection` bean. Reuse it to preserve context caching.
- `ModuleTestAuditConfig`: `AuditorAware<UUID>` for Modulith slices that do not load `PersistenceConfig`.
- `@ApplicationModuleTest` and `@DataJpaTest` must not extend `BaseIT`.
- Naming convention: 1:1 with class under test, suffix `Test` (unit/slice) or `IT` (integration). Exceptions: `*FlowIT`, `*ModuleIT`, `*ModularityTests`, `*ApiIT`, `*SecurityIT`.

## Unit tests
- `@ExtendWith(MockitoExtension.class)` with `@Mock`/`@InjectMocks` for handlers/services.
- Strict and minimal stubbing; do not stub what is not used.
- Prefer real domain objects; mock only collaborators (repos, APIs, publishers, gateways, clock when applicable).
- AssertJ (`assertThat`, `assertThatThrownBy`, `assertThatCode`); verify interactions only when they matter to the contract.
- `@ParameterizedTest` for input/validation matrices.

## Object Mother / test data (preferred pattern)
- Use **Object Mother** (or small fixtures) per module (`support`/`fixture`/`mother`), named by business meaning: `ProductMother.active()`, `OrderMother.pendingOwnedBy(userId)`, etc.
- Safe/deterministic defaults; override only values relevant to the assertion (make intent explicit).
- Deterministic IDs/dates/money (`UUID.fromString(...)`, fixed `BigDecimal`, fixed `Clock` when time matters). No randomness unless randomness is the behavior.
- Use Builder only when variations grow; do not create premature generic builders.
- Do not share mutable state between tests. No "god fixture" with too many hidden options.

## Web/slice tests (`@WebMvcTest`)
- Validate 200/201/204 happy path + 400/401/403/404/409/412/428 as per contract.
- Verify `ProblemDetail` (`code`, status, relevant detail) and headers (`Location` on 201, `ETag` on versioned resources).
- `@MockitoBean` for controller dependencies.
- Do not disable security without explicit justification. If `@AutoConfigureMockMvc(addFilters = false)` is used to isolate mapping/validation, document it in the test.
- If the controller requires `@AuthenticationPrincipal Jwt`, register `AuthenticationPrincipalArgumentResolver` in a `@TestConfiguration` (`WebMvcConfigurer`) and set a test `Jwt` in `SecurityContextHolder` via `RequestPostProcessor` (UUID subject + tokenValue). This avoids `Jwt` instantiation failures in slices without filters.
- Use imports (no inline FQCN) for test annotations/classes.

## JPA slice (`@DataJpaTest`)
- Always with real PostgreSQL (`@Import(TestcontainersConfiguration.class)` / `@ServiceConnection`), never H2.
- Test real queries/specifications/mappings/constraints; cover happy path and edges (empty, filter, order, pagination, constraint).
- Deterministic data; cleanup by transaction (default) or explicit as needed.

## Module slices (`@ApplicationModuleTest`)
- Prefer several slices per module by capability/use case instead of one giant `*ModuleIT`.
- Default bootstrap `STANDALONE`. Use real dependencies only when behavior requires it.
- Typical imports: `@Import({TestcontainersConfiguration.class, ModuleTestAuditConfig.class})` + `@ActiveProfiles("test")`.
- `@TestPropertySource` for properties required by slice beans (imported, no FQCN).
- Mock ports from other modules with `@MockitoBean`; never touch another module's internals.
- FK fixtures in STANDALONE: insert minimal deterministic rows via `JdbcTemplate`/`@Sql`; do not load other modules just for fixtures.
- Verify through handler/query (application contract) with real DB.

## Integration / E2E
- Full context: extend `BaseIT`.
- Black-box HTTP flows (`HttpClient`) for end-to-end contract. JWT auth via real login or test helper.
- Async events: prefer `Scenario` (Modulith, `@EnableScenarios`) for publish + wait-for-state-change; Awaitility when it does not fit. Never `Thread.sleep`.
- RANDOM_PORT isolation: `@Transactional` on the test does NOT roll back HTTP commits made by the server. Use deterministic unique data or explicit cleanup (`@BeforeEach/@AfterEach` TRUNCATE / `@Sql` AFTER_TEST_METHOD). Avoid `@DirtiesContext` unless necessary.
- In in-process slices (`@DataJpaTest`, etc.) transactional rollback does apply by default.
- **Security/auth flows that cross HTTP + security filter chain + persistence MUST have at least one real integration test** (`@SpringBootTest` + `@AutoConfigureMockMvc` or `BaseIT` + Testcontainers/Postgres). Do **not** rely only on unit tests with mocked repos/handlers for auth filters, session/cookie auth, JWT/OIDC flows, or ownership checks.
- **Per-request auth/session lookups must be read-only.** Never mutate a versioned JPA entity in a hot auth path (e.g. `touch()` on a `@Version` session). If last-seen is needed, use a throttled native/bulk update. Add a concurrency/regression test (parallel requests with same credential/session) for any new auth/session mechanism.

## Flaky-test guardrails
- No sleeps, no order dependence, no uncontrolled random ports/times.
- Do not depend on system time unless `Clock` is controlled.
- Versioned resource => assert ETag/If-Match/412/428 when applicable.
- Clean only what is needed; prefer unique data over global deletion when viable.

## Commands
- Narrow: `cd apps/backend && .\mvnw.cmd -ntp "-Dtest=MyTest" test`
- Integration: `cd apps/backend && .\mvnw.cmd -ntp "-Dit.test=MyIT" failsafe:integration-test failsafe:verify`
- Full gate: `pnpm verify`

## Checklist
- [ ] correct slice  [ ] happy + edge/error path  [ ] deterministic  [ ] @DisplayName + behavior-named test  [ ] clear Object Mother/fixture  [ ] real Postgres for persistence  [ ] 400/401/403/404/409/412/428 when applicable  [ ] security/auth/persistence path has real integration test (not only mocked unit tests)  [ ] auth/session read path is read-only; parallel-request regression test if per-request auth touches DB  [ ] no flakes  [ ] gate green
