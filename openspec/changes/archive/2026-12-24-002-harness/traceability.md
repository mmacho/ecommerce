# Traceability Matrix — 002-harness

Maps each harness scenario/requirement to executable checks and evidence.

## Command / CI evidence

| Check | Command / Workflow | Evidence |
|---|---|---|
| Full local gate | `pnpm verify` | Spotless, Checkstyle, Modulith, JaCoCo>=82%, SpotBugs+FindSecBugs, PMD, backend tests, frontend lint/typecheck/unit/build, OpenAPI drift |
| Backend gate | `cd apps/backend && ./mvnw -B -ntp test-compile spotless:check checkstyle:check verify` | Same backend gates |
| Mutation (isolated) | `cd apps/backend && .\mvnw.cmd verify -P mutation "-Dspring-boot.run.profiles=local"` | PIT 1.31.1, mutationThreshold 70% |
| CI backend | `.github/workflows/ci-backend.yml` | Backend verify on push/PR |
| CI frontend | `.github/workflows/ci-frontend.yml` | Frontend gate + unit tests |
| CI E2E | `.github/workflows/ci-e2e.yml` | Playwright critical flows |
| CodeQL | `.github/workflows/codeql.yml` | Java SAST |
| Gitleaks | `.github/workflows/gitleaks.yml` | Secret scanning |
| SBOM/SCA | `.github/workflows/sbom-sca.yml` | CycloneDX + Trivy HIGH/CRITICAL |

## Scenario matrix

| Requirement / Scenario | Test / Check | Evidence (file) | Status |
|---|---|---|---|
| JaCoCo report + 80% (now 82%) threshold | `jacoco-maven-plugin` check bound to verify | `apps/backend/pom.xml`, `pnpm verify` | Covered |
| ArchUnit: domain must not access web | `ArchitectureRulesTest` | `apps/backend/src/test/java/com/shopstack/ArchitectureRulesTest.java` | Covered |
| ArchUnit: service not used from other module | `ArchitectureRulesTest` | `apps/backend/src/test/java/com/shopstack/ArchitectureRulesTest.java` | Covered |
| ArchUnit: controller does not access foreign repo | `ArchitectureRulesTest` | `apps/backend/src/test/java/com/shopstack/ArchitectureRulesTest.java` | Covered |
| ArchUnit: Lombok/JPA entity policy | `ArchitectureRulesTest` | `apps/backend/src/test/java/com/shopstack/ArchitectureRulesTest.java` | Covered |
| Modulith boundaries/events | `ShopModularityTests` (`@Order(1)`) | `apps/backend/src/test/java/com/shopstack/ShopModularityTests.java` | Covered |
| No System.out/err/printStackTrace and no unjustified var | `ForbiddenSourcePatternsTest` | `apps/backend/src/test/java/com/shopstack/ForbiddenSourcePatternsTest.java` | Covered |
| JUnit class order (architecture before behavior) | `junit-platform.properties` + `@Order` | `apps/backend/src/test/resources/junit-platform.properties` | Covered |
| Controller slice @WebMvcTest (no full context/Postgres) | WebMvc tests per controller | `ProductControllerWebMvcTest`, `OrderControllerWebMvcTest`, `PaymentControllerWebMvcTest`, `CartControllerWebMvcTest`, `NotificationControllerWebMvcTest`, `AuthControllerWebMvcTest` | Covered |
| Repository slice @DataJpaTest with shared Testcontainers | `ProductRepositoryDataJpaIT` | `apps/backend/src/test/java/com/shopstack/catalog/internal/ProductRepositoryDataJpaIT.java` | Covered |
| User cannot access/modify another user's resource (403/404) | Integration ownership case | `OrdersFlowIT#userCannotReadAnotherUsersOrder` | Covered (order read); extend as new endpoints appear |
| Validation 400 with stable ProblemDetail (`validation-failed`) | WebMvc validation tests | `*ControllerWebMvcTest` (400 + `code=validation-failed`) for mutable endpoints | Covered |
| Critical service state branches (orders/payments/cart/identity) | Unit/service tests | `OrderServiceTest`, `PaymentServiceTest`, `CartServiceTest`, `AuthServiceTest` | Covered (core branches) |
| Order cancel paid/not cancelable | `OrderServiceTest#cancel_paidOrder_conflictsAndDoesNotReleaseStock` | `orders/internal/service/OrderServiceTest.java` | Covered |
| Order cancel forbidden/not found | `OrderServiceTest#cancel_forbidsOtherUser`, `#cancel_notFound_throws` | `orders/internal/service/OrderServiceTest.java` | Covered |
| Payment transition idempotent | `PaymentServiceTest#simulate_duplicateIsIdempotent` | `payments/internal/service/PaymentServiceTest.java` | Covered |
| Payment forbidden/not found/bad secret/non-pending cancel | `PaymentServiceTest` cases | `payments/internal/service/PaymentServiceTest.java` | Covered |
| Cart stock conflict / limits / missing cart | `CartServiceTest` cases | `cart/internal/service/CartServiceTest.java` | Covered |
| Identity duplicate register / invalid credentials | `AuthServiceTest` cases | `identity/internal/service/AuthServiceTest.java` | Covered |
| Frontend unit tests + coverage threshold | Vitest + v8 coverage thresholds 60% | `apps/frontend/angular.json`, `apps/frontend/src/app/core/**/*.spec.ts` | Covered |
| A11y smoke (critical storefront) | Playwright a11y smoke | `e2e/tests/a11y-smoke.spec.ts` | Covered (smoke); checkout/axe follow-up pending |
| MCP disabled by default / read-only / JWT when enabled | Config + security + MCP tests | `application.yml`, `McpServerSecurityConfig`, `CatalogMcpToolsTest` | Covered |
| BootUI optional/disabled by default | Config | `application.yml` (`BOOTUI_*:off`) | Covered |

## Notes
- `002-harness` remains open (not archived) per request.
- Mutation profile is isolated (`-P mutation`) due to cost; not in default `pnpm verify`.
- When new mutable/protected endpoints are added, add WebMvc 400 + ownership 403/404 cases and update this matrix.
