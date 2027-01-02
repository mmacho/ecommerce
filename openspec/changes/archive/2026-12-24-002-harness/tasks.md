# Tareas - Harness de verificación y feedback loop

## 0 - Descubrimiento y especificación

- [x] Escribir `proposal.md` con impacto y fuera de alcance.
- [x] Escribir la spec delta en `specs/harness/spec.md` con requisitos SHALL y escenarios.
- [x] Documentar decisiones, alternativas y trade-offs en `design.md`.
- [x] Registrar ADRs en `docs/adr/` para las decisiones con consecuencias de largo plazo.

## 1 - JaCoCo

- [x] Añadir `jacoco-maven-plugin` en `apps/backend/pom.xml`: `prepare-agent`, goals `report` y `check` ligados al phase `verify`, regla `BUNDLE/LINE/COVEREDRATIO >= 0.80`.
- [x] Verificar que `mvn verify` genera `target/site/jacoco` y que el check falla bajo el umbral.

## 2 - ArchUnit

- [x] Añadir la dependencia `com.tngtech.archunit:archunit-junit5`.
- [x] Crear la clase de pruebas ArchUnit con reglas de capa (dominio/web/repositorios/controladores) y política Lombok limitada.

## 3 - CI y gates

- [x] Añadir workflow de CodeQL para Java en `.github/workflows/`.
- [x] Añadir workflow de Gitleaks.
- [x] Añadir el guard de `System.out` / `System.err` / `printStackTrace` en `src/main/java` y `var` sin justificación (`ForbiddenSourcePatternsTest`).
- [x] Documentar en `AGENTS.md` las reglas de seguridad (endpoints públicos permitidos, `csrf().disable()` justificado por stateless JWT).

## 4 - Orden de pruebas de arquitectura

- [x] Crear `apps/backend/src/test/resources/junit-platform.properties` con `junit.jupiter.testclass.order.default=org.junit.jupiter.api.ClassOrderer$OrderAnnotation`.
- [x] Anotar con `@Order` las clases ArchUnit y Modulith (valores menores que las de comportamiento).

## 5 - Disciplina TDD

- [x] Declarar en `AGENTS.md` la regla: el flujo de un cambio comienza con un test rojo, luego verde y refactor.

## 6 - Tests baratos

- [x] Tests unitarios puros (JUnit + AssertJ/Mockito) para reglas sin dependencias externas (catalog/cart/notifications/payments/shared/web).
- [x] Tests `@WebMvcTest` + MockMvc para controladores (sin levantar contexto ni PostgreSQL). (Product/Order/Payment/Cart/Notification/Auth)
- [x] Tests `@DataJpaTest` para persistencia, reutilizando contenedor Testcontainers compartido. (`ProductRepositoryDataJpaIT`)

## 7 - Comportamiento observable

- [x] Cobertura de flujos existentes con Testcontainers/Modulith y tests de servicio (regresión/contratos).
- [x] Añadir caso explícito: usuario autenticado no puede modificar recursos de otro usuario (403/404). (`OrdersFlowIT#userCannotReadAnotherUsersOrder`)
- [x] Añadir casos explícitos de validación 400 con payload de error esperado por endpoint. (WebMvcTest por controlador mutable)

## 8 - DevTools

- [x] `spring-boot-devtools` presente en `apps/backend/pom.xml`.

## 9 - Comando único de verificación

- [x] Declarar en `AGENTS.md` el comando único (`pnpm verify`) y el comando backend (`./mvnw -B -ntp test-compile spotless:check checkstyle:check verify`).

## 10 - Opcionales (fuera por defecto)

- [x] BootUI: starter `com.julien-dubois.bootui:bootui-spring-boot-starter` con `bootui.enabled=${BOOTUI_ENABLED:off}`, `bootui.mcp.enabled=${BOOTUI_MCP_ENABLED:off}`, y reglas de diagnóstico ampliadas.
- [x] MCP de Spring AI para la aplicación (compatibilidad verificada, implementación read-only).
  - Compatibilidad verificada (2026-12-24): Spring AI `2.1.1` / Boot `4.2.x` / Java 25.
  - Implementado: MCP catalog read-only (`searchProducts`/`getProductDetails`), `shopstack.mcp.enabled=false` por defecto, `/mcp` requiere JWT auth, ADR `0011-spring-ai-mcp-server.md`.

## 11 - Verificación y cierre

- [x] `pnpm verify` en verde (Spotless, Checkstyle, Modulith, JaCoCo >= 82%, SpotBugs+FindSecBugs, PMD, ArchUnit, tests, frontend gates).
- [x] Tasks marcados solo cuando el escenario correspondiente está cubierto.
- [x] `openspec archive 2026-12-24-002-harness` (cerrado por decision explicita del usuario, 2027-01-02).

## 12 - Fase A - Hardening Maven (harness)

- [x] `maven-enforcer-plugin`: Java >= 25, Maven >= 3.9.
- [x] `maven-compiler-plugin` explícito (`release` 25, `parameters=true`).
- [x] `maven-dependency-plugin` + surefire/failsafe `argLine` con Mockito agent (sin self-attach warning).
- [x] `maven-failsafe-plugin` configurado para `*IT` (convención).
- [x] `git-commit-id-maven-plugin` (info de build/commit).
- [x] `spotbugs-maven-plugin` + `findsecbugs-plugin` (con exclusiones justificadas).
- [x] `maven-pmd-plugin` (CPD/PMD) bloqueante en verify.
- [x] Perfiles: `m2e` (ignorar checkstyle/spotless en Eclipse), `local-owasp` (dependency-check), `local-sbom` (CycloneDX + Trivy opcional).
- [x] Plugins de gestión declarados: `versions-maven-plugin`, `build-helper-maven-plugin`.

## 13 - Fase B - Formato y estilo

- [x] Migrar Spotless de google-java-format a Spring Java Format (commit aislado de reformateo).
- [x] Prohibir `var` (guard de código fuente, con excepción justificada `var-ok:`).
- [x] Refactor de usos existentes de `var`.

## 14 - Fase C - Código

- [x] Lombok limitado (`@Slf4j`, `@RequiredArgsConstructor`, getters/setters puntuales; prohibido en entidades JPA `@Data/@Value/@Builder/@EqualsAndHashCode/@ToString`) vía dependencia opcional + regla ArchUnit.
- [x] JPA static metamodel para Specifications (eliminar strings mágicos como `"name"`).

## 15 - Fase D - Config agéntica

- [x] Revisar AGENTS/skills/configs contra estructura del repo y buenas prácticas aplicables.
- [x] Adelgazar/enrutar AGENTS: índice + `docs/engineering/agentic-config.md`.
- [x] Validar skills (frontmatter/estructura) y ajustar skill JPA para metamodel.
- [x] Añadir `REVIEW.md` y alinear `opencode.json`/`.codex/config.toml` (revisados; sin cambios de riesgo).

## 16 - Fase E - Frontend equivalente

- [x] Mejoras equivalentes en frontend: format check + tests en verify, ESLint `no-explicit-any`.
- [x] Alinear con referencias oficiales: https://angular.dev/ai/agent-skills, https://angular.dev/assets/context/best-practices.md, https://angular.dev/ai/develop-with-ai.

## 17 - Fase V2-A - Tests de comportamiento/seguridad (backend)

- [x] Añadir tests `@WebMvcTest` + MockMvc para controladores (validación, mapeo de errores, sin contexto completo ni PostgreSQL). (Product/Order/Payment/Cart/Notification/Auth)
- [x] Añadir tests `@DataJpaTest` para persistencia/specs/queries críticas reutilizando Testcontainers PostgreSQL compartido (nunca H2). (`ProductRepositoryDataJpaIT`)
- [x] Añadir caso explícito por endpoint protegido/mutable: usuario A no puede acceder/modificar recurso de B (403/404) y el recurso no cambia. (`OrdersFlowIT#userCannotReadAnotherUsersOrder`)
- [x] Añadir casos explícitos de validación 400 con payload `ProblemDetail` estable (`code=validation-failed`) por endpoint mutable. (WebMvcTest por controlador mutable)
- [x] Cubrir ramas/casos críticos en servicios de estado (`orders`/`payments`/`cart`/`identity`). (`OrderServiceTest`, `PaymentServiceTest` ampliado, `CartServiceTest` ampliado, `AuthServiceTest`)

## 18 - Fase V2-B - Cobertura y mutation testing

- [x] Ratcheting JaCoCo: subir umbral gradualmente (80% -> 82%) solo con build verde; nunca bajar.
- [x] Definir política de cobertura por paquetes críticos (`orders/payments/identity`) y exclusiones justificadas explícitas. (umbral global 82%; exclusiones: `*Application`, `*Config`, `*Seeder`, `*_` metamodel)
- [x] Añadir mutation testing con PIT (Maven) en perfil aislado `mutation`; PIT actualizado a 1.31.1 (funciona en JDK 25), threshold 70%, targetClasses `internal`+`shared.error`.
- [x] Asegurar que PIT corre al menos sobre paquetes críticos y falla bajo umbral. (`mutationThreshold=70`, `coverageThreshold=80`, perfil `mutation`)

## 19 - Fase V2-C - Seguridad/SCA en CI

- [x] Generar SBOM CycloneDX como artefacto de build/CI. (`.github/workflows/sbom-sca.yml`)
- [x] Añadir escaneo de dependencias/vulnerabilidades (Trivy/OWASP) en CI con umbral acordado (fail en High/Critical). (Trivy sobre SBOM en CI; OWASP en perfil local)
- [x] Definir política de allowlist temporal con owner, justificación y fecha de expiración. (`docs/security/runbook.md`)
- [x] Documentar en runbook que GitHub Push Protection/secret scanning está habilitado en el repo. (`docs/security/runbook.md`)

## 20 - Fase V2-D - Frontend guardrails (equivalente)

- [x] Añadir umbral de cobertura frontend (Vitest coverage) con ratcheting. (Vitest, `@vitest/coverage-v8`, umbral 60% en `angular.json`; cobertura actual ~80% lines)
- [x] Añadir smoke a11y (Playwright) para flujo crítico storefront (`e2e/tests/a11y-smoke.spec.ts`; ampliar a checkout/axe cuando haya entorno E2E estable).
- [x] Revisar si hacen falta reglas lint de arquitectura/imports frontend (solo si aportan, sin sobreingeniería). (no necesarias por ahora; ESLint + boundaries actuales suficientes)

## 21 - Trazabilidad

- [x] Matriz escenario/spec -> test/check -> evidencia. (`openspec/changes/2026-12-24-002-harness/traceability.md`)

## 22 - Cierre

- [x] `openspec archive 2026-12-24-002-harness` (cerrado por decision explicita del usuario, 2027-01-02).

## 23 - Follow-up improvements (en 002, revisar 1 a 1; no archivar hasta cerrar/descartar P0)

### P0 - Paridad CI/local
- [x] CI backend: usar `./mvnw -B -ntp verify` en `.github/workflows/ci-backend.yml` (JaCoCo, SpotBugs/FindSecBugs, PMD, failsafe IT). Artifact `openapi.json`.
- [x] CI frontend: añadir `format:check` y `ng test --watch=false --coverage` en `.github/workflows/ci-frontend.yml`.
- [x] `scripts/verify-all.mjs`: ejecutar frontend tests con `--coverage` para que `coverageThresholds` sea gate real.
- [x] Normalizar nombres/pinning coherente de GitHub Actions (revisado; workflows con nombres claros y majors coherentes; ajustar a SHA pinning si se decide política más estricta).

### P1 - Robustez técnica
- [x] `spring-boot-maven-plugin`: goal `build-info`.
- [x] `GlobalExceptionHandler`: cubrir missing param, no resource 404, method not supported 405, media type 415, constraint violation 400, access denied 403.
- [x] Observabilidad (tracing real mínimo): bridge OTel + sampling por env + `traceId/spanId` en logs. Export OTLP opcional/apagado por defecto (`management.tracing.export.enabled=false`, endpoint por env) y exporter OTLP en pom.
- [x] PIT: `failWhenNoMutations=true` y mutators explícitos (`STRONGER`) configurados en perfil `mutation`.

### P2 - Mejora de harness
- [x] Maven Enforcer: `banDuplicatePomDependencyVersions` (y `requireNoRepositories`) activo. `requireUpperBoundDeps` evaluado: no activado por ruido/transitivas.
- [x] Evaluar `forbiddenapis`: no adoptado por ahora (cobertura suficiente con ForbiddenSourcePatternsTest + PMD + SpotBugs/FindSecBugs + ErrorProne).
- [x] Publicar artifacts CI: JaCoCo report, surefire/failsafe y frontend coverage artifacts en workflows.
- [x] Validación automática de skills (`scripts/validate-skills.mjs`) en `pnpm verify` y CI backend.
- [x] Limpiar mojibake en labels de `scripts/verify-all.mjs`.
- [x] Revisar drift documental clave (002 spec/tasks, umbral 82%, comando verify).
- [x] Documentar convención de formato: Spring Java Format (Java) + Spotless sortPom (POM) + Prettier frontend (`docs/engineering/agentic-config.md`).
- [x] Añadir política de actualización de dependencias: `.github/dependabot.yml` (maven/npm/github-actions, semanal).
- [x] Añadir scripts frontend de conveniencia: `test:coverage` y `verify` en `apps/frontend/package.json`.

## 24. Auditoría versiones / harness / skills

- [x] Actualizar versiones backend (patch/minor seguros): spring-javaformat 0.0.48, spotbugs-maven-plugin 4.10.5.0, springdoc 3.3.1, enforcer 3.7.0, build-helper 3.9.0, versions-maven-plugin 2.26.0, cyclonedx 2.9.3.
- [x] Evaluar/aplicar majors: dependency-check-maven 13.1.0, git-commit-id-maven-plugin 10.1.1 (clean verify OK).
- [x] Actualizar frontend/e2e: Angular 22.3.4, vitest ^5.1.2 alineado, Playwright ^1.66.1; TypeScript mantenido en ~6.0.2 (compat Angular 22).
- [x] Revisar best practices SpotBugs/ErrorProne/NullAway/JaCoCo/PIT/PMD/Surefire-Failsafe y ajustar config. (ErrorProne+NullAway; NullAway ERROR en main / WARN en tests; exclusiones Entity/Embeddable/MappedSuperclass; fixes NP/HRS/nullable reales; SpotBugs 4.10.5.0; `-implicit:none` clean build. Pendiente menor: ampliar PMD, mutators PIT.)
- [x] Revisar best practices Playwright/Vitest y alinear qa-e2e/skills con guías oficiales (Angular + Playwright). (Skills qa-e2e/frontend-angular-feature referencian baseline oficial; Vitest coverage gate activo; Playwright retries/trace/screenshot/CI).
- [x] Decidir skills oficiales instalables vs custom (evitar duplicación; custom = delta del repo). (Mantener custom como delta del repo; usar oficiales como baseline externa. Angular: instalar `angular-developer`/`angular-new-app` desde distribución oficial cuando se necesite en entorno agente; Playwright: usar refs/docs oficiales + skill best-practices si se instala.)
- [x] Revisar/corregir caracteres raros/mojibake en skills/docs del repo. Escaneo y corrección aplicada.

## 25. Adaptación ub-mode (Uncle Bob) al harness Java/Maven/Spring Boot

- [x] Añadir PMD CPD (`cpd-check`) al verify para detectar duplicación (equivalente DRY). Umbral inicial conservador (`minimumTokens=75`, ignore literals/identifiers, excludes generated sources).
- [x] Añadir reglas PMD de complejidad (CyclomaticComplexity/CognitiveComplexity) con umbral bajo ruido (equivalente práctico a CRAP<10). (Refactor aplicado en OrderService/PaymentSimulator para cumplir.)
- [x] Formalizar gate de mutación: PIT en perfil `mutation` + `failWhenNoMutations=true`; ejecución manual/periódica (no en verify por coste).
- [x] Añadir skill/metodología `workflow-ub-discipline` (adaptada a Java/Maven/Angular): TDD, refactor seguro, root-cause, boundary discipline, idempotencia, test behavior not implementation; mapeo a Maven (JaCoCo/PMD/CPD/PIT).
- [x] Documentar mapeo ub-mode -> Maven (CRAP->JaCoCo+PMD complexity+coverage, DRY->CPD, Mutator->PIT) en docs/engineering/agentic-config.md.

## 26. Load/performance opcional (Gatling)
- [x] Añadir módulo `gatling-tests/` (Maven, Java DSL) con ejemplo `CatalogBrowseSimulation` (catalog browse).
- [x] Documentar uso (README) y config agéntica (skill `qa-load-gatling`, AGENTS, docs). No gate de verify/CI.

## 27. Spring Test Profiler (evaluado)
- [x] Evaluado `spring-test-profiler` (PragmaTech). Decisión: **no gate / no obligatorio** por ahora (versión 0.5.2, estado prototype). Opcional como diagnóstico de context caching (`testRuntimeOnly`, reporte/artifact) cuando la suite crezca; no bloquear CI.

## 28. Diseño use-case oriented + SOLID/DRY (adoptado)
- [x] Documentar en AGENTS/backend AGENTS: programación orientada a caso de uso (nombre/paquete por intención de negocio, un punto de entrada por caso de uso), handler orquestador + use case con lógica.
- [x] Aplicar SOLID con criterio (SRP por caso de uso, OCP por adición de casos de uso, DIP en puertos; sin interfaces por si acaso) y DRY solo para duplicación real (evitar abstracción prematura).
- [x] Refactor piloto `catalog/products` a slice por caso de uso (controller por caso de uso, command/query DTO, handler, use case, mapper/finder inyectables) y replicar al resto del backend si queda verde. (evidencia: `catalog/internal/application/*` por use case + handlers/use cases; verificado en repo)
