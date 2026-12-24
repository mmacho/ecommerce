# Tareas - Harness de verificacion y feedback loop

## 0 - Descubrimiento y especificacion

- [x] Escribir `proposal.md` con impacto y fuera de alcance.
- [x] Escribir la spec delta en `specs/harness/spec.md` con requisitos SHALL y escenarios.
- [x] Documentar decisiones, alternativas y trade-offs en `design.md`.
- [x] Registrar ADRs en `docs/adr/` para las decisiones con consecuencias de largo plazo.

## 1 - JaCoCo

- [x] A�adir `jacoco-maven-plugin` en `apps/backend/pom.xml`: `prepare-agent`, goals
      `report` y `check` ligados al phase `verify`, regla `BUNDLE/LINE/COVEREDRATIO >= 0.80`.
- [x] Verificar que `mvn verify` genera `target/site/jacoco` y que el check falla bajo el
      umbral.

## 2 - ArchUnit

- [x] A�adir la dependencia `com.tngtech.archunit:archunit-junit5`.
- [x] Crear la clase de pruebas ArchUnit con reglas de capa (dominio/web/repositorios/controladores)
      y politica Lombok limitada.

## 3 - CI y gates

- [x] A�adir workflow de CodeQL para Java en `.github/workflows/`.
- [x] A�adir workflow de Gitleaks.
- [x] A�adir el guard de `System.out` / `System.err` / `printStackTrace` en
      `src/main/java` y `var` sin justificacion (`ForbiddenSourcePatternsTest`).
- [x] Documentar en `AGENTS.md` las reglas de seguridad (endpoints publicos permitidos,
      `csrf().disable()` justificado por stateless JWT).

## 4 - Orden de pruebas de arquitectura

- [x] Crear `apps/backend/src/test/resources/junit-platform.properties` con
      `junit.jupiter.testclass.order.default=org.junit.jupiter.api.ClassOrderer$OrderAnnotation`.
- [x] Anotar con `@Order` las clases ArchUnit y Modulith (valores menores que las de
      comportamiento).

## 5 - Disciplina TDD

- [x] Declarar en `AGENTS.md` la regla: el flujo de un cambio comienza con un test rojo,
      luego verde y refactor.

## 6 - Tests baratos

- [x] Tests unitarios puros (JUnit + AssertJ/Mockito) para reglas sin dependencias externas
      (catalog/cart/notifications/payments/shared/web).
- [ ] Tests `@WebMvcTest` + MockMvc para controladores (sin levantar contexto ni PostgreSQL).
- [ ] Tests `@DataJpaTest` para persistencia, reutilizando contenedor Testcontainers compartido.

## 7 - Comportamiento observable

- [x] Cobertura de flujos existentes con Testcontainers/Modulith y tests de servicio (regresion/contratos).
- [ ] A�adir caso explicito: usuario autenticado no puede modificar recursos de otro usuario (403/404).
- [ ] A�adir casos explicitos de validacion 400 con payload de error esperado por endpoint.

## 8 - DevTools

- [x] `spring-boot-devtools` presente en `apps/backend/pom.xml`.

## 9 - Comando unico de verificacion

- [x] Declarar en `AGENTS.md` el comando unico (`pnpm verify`) y el comando backend
      (`./mvnw -B -ntp test-compile spotless:check checkstyle:check verify`).

## 10 - Opcionales (fuera por defecto)

- [x] BootUI: starter `com.julien-dubois.bootui:bootui-spring-boot-starter` con
      `bootui.enabled=${BOOTUI_ENABLED:off}`, `bootui.mcp.enabled=${BOOTUI_MCP_ENABLED:off}`,
      y reglas de diagnostico ampliadas.
- [x] MCP de Spring AI para la aplicacion (compatibilidad verificada, implementacion read-only).
  - Compatibilidad verificada (2026-12-24): Spring AI `2.1.1` / Boot `4.2.x` / Java 25.
  - Implementado: MCP catalog read-only (`searchProducts`/`getProductDetails`), `shopstack.mcp.enabled=false` por defecto, `/mcp` requiere JWT auth, ADR `0011-spring-ai-mcp-server.md`.

## 11 - Verificacion y cierre

- [x] `pnpm verify` en verde (Spotless, Checkstyle, Modulith, JaCoCo >= 80%, SpotBugs+FindSecBugs, PMD, ArchUnit, tests, frontend gates).
- [x] Tasks marcados solo cuando el escenario correspondiente esta cubierto (A-E cerradas; quedan pendientes puntuales 6/7/archivo).
- [ ] `openspec archive 002-harness`.

## 12 - Fase A - Hardening Maven (harness)

- [x] `maven-enforcer-plugin`: Java >= 25, Maven >= 3.9.
- [x] `maven-compiler-plugin` explicito (`release` 25, `parameters=true`).
- [x] `maven-dependency-plugin` + surefire/failsafe `argLine` con Mockito agent (sin self-attach warning).
- [x] `maven-failsafe-plugin` configurado para `*IT` (convencion).
- [x] `git-commit-id-maven-plugin` (info de build/commit).
- [x] `spotbugs-maven-plugin` + `findsecbugs-plugin` (con exclusiones justificadas).
- [x] `maven-pmd-plugin` (CPD/PMD) bloqueante en verify.
- [x] Perfiles: `m2e` (ignorar checkstyle/spotless en Eclipse), `local-owasp` (dependency-check), `local-sbom` (CycloneDX + Trivy opcional).
- [x] Plugins de gestion declarados: `versions-maven-plugin`, `build-helper-maven-plugin`.

## 13 - Fase B - Formato y estilo

- [x] Migrar Spotless de google-java-format a Spring Java Format (commit aislado de reformateo).
- [x] Prohibir `var` (guard de codigo fuente, con excepcion justificada `var-ok:`).
- [x] Refactor de usos existentes de `var`.

## 14 - Fase C - Codigo

- [x] Lombok limitado (`@Slf4j`, `@RequiredArgsConstructor`, getters/setters puntuales; prohibido en entidades JPA `@Data/@Value/@Builder/@EqualsAndHashCode/@ToString`) via dependencia opcional + regla ArchUnit.
- [x] JPA static metamodel para Specifications (eliminar strings magicos como `"name"`).

## 15 - Fase D - Config agentica

- [x] Revisar AGENTS/skills/configs contra estructura del repo y buenas practicas aplicables.
- [x] Adelgazar/enrutar AGENTS: indice + `docs/engineering/agentic-config.md`.
- [x] Validar skills (frontmatter/estructura) y ajustar skill JPA para metamodel.
- [ ] A�adir `REVIEW.md` y alinear `opencode.json`/`.codex/config.toml` (pendiente menor).

## 16 - Fase E - Frontend equivalente

- [x] Mejoras equivalentes en frontend: format check + tests en verify, ESLint `no-explicit-any`.
- [x] Alinear con referencias oficiales: https://angular.dev/ai/agent-skills, https://angular.dev/assets/context/best-practices.md, https://angular.dev/ai/develop-with-ai.
## 17 - Fase V2-A - Tests de comportamiento/seguridad (backend)

- [x] A�adir tests `@WebMvcTest` + MockMvc para controladores (validaci�n, mapeo de errores, sin contexto completo ni PostgreSQL). (ejemplo: `ProductControllerWebMvcTest`)
- [x] A�adir tests `@DataJpaTest` para persistencia/specs/queries cr�ticas reutilizando Testcontainers PostgreSQL compartido (nunca H2). (ejemplo: `ProductRepositoryDataJpaTest`)
- [x] A�adir caso explicito por endpoint protegido/mutable: usuario A no puede acceder/modificar recurso de B (403/404) y el recurso no cambia. (ejemplo: `OrdersFlowTests#userCannotReadAnotherUsersOrder`)
- [ ] A�adir casos explicitos de validacion 400 con payload `ProblemDetail` estable (code/title/detail/errors) por endpoint.
- [ ] Cubrir ramas/casos cr�ticos en servicios de estado (`orders`/`payments`/`cart`/`identity`).

## 18 - Fase V2-B - Cobertura y mutation testing

- [ ] Ratcheting JaCoCo: subir umbral gradualmente (80% -> objetivo acordado) solo con build verde; nunca bajar.
- [ ] Definir pol�tica de cobertura por paquetes cr�ticos (`orders/payments/identity`) y exclusiones justificadas expl�citas.
- [ ] A�adir mutation testing con PIT (Maven) en perfil/gate acordado; configurar mutators/threshold inicial y documentar coste/tiempo. (bloqueado en JDK 25: PIT 1.19.4 falla con `Unsupported class file major version 69`; perfil `mutation` dejado en pom)
- [ ] Asegurar que PIT corre al menos sobre paquetes cr�ticos y falla bajo umbral.

## 19 - Fase V2-C - Seguridad/SCA en CI

- [x] Generar SBOM CycloneDX como artefacto de build/CI. (`.github/workflows/sbom-sca.yml`)
- [x] A�adir escaneo de dependencias/vulnerabilidades (Trivy/OWASP) en CI con umbral acordado (fail en High/Critical). (Trivy sobre SBOM en CI; OWASP en perfil local)
- [x] Definir pol�tica de allowlist temporal con owner, justificaci�n y fecha de expiraci�n. (`docs/security/runbook.md`)
- [x] Documentar en runbook que GitHub Push Protection/secret scanning est� habilitado en el repo. (`docs/security/runbook.md`)

## 20 - Fase V2-D - Frontend guardrails (equivalente)

- [ ] A�adir umbral de cobertura frontend (Vitest coverage) con ratcheting.
- [ ] A�adir smoke a11y (Playwright/axe) para flujo cr�tico storefront/checkout.
- [ ] Revisar si hacen falta reglas lint de arquitectura/imports frontend (solo si aportan, sin sobreingenier�a).

## 21 - Fase V2-E - Skills y consistencia agente

- [x] Crear skill `spring-security` (JWT stateless, allowlist, CSRF justificado, `/mcp` auth, tests 401/403).
- [x] Crear skill `testing` (JUnit5/AssertJ/Mockito/Testcontainers/Modulith/Awaitility, sin H2).
- [x] Crear skill `archunit` (a�adir/ejecutar reglas, no debilitar).
- [x] Crear skill `spring-boot-core` (acotada a convenciones Boot 4.2/Java 25 del repo).
- [x] Crear skill `maven-quality-gate` (JaCoCo argLine, surefire/failsafe, SpotBugs/PMD/format, verify).
- [x] Validar skills (frontmatter nombre=carpeta, descripci�n cu�ndo usarla, ejemplos reales del repo, sin duplicar AGENTS).

## 22 - Fase V2-F - Higiene agentica y documentaci�n

- [x] Revisar que no haya duplicidades en ficheros ag�nticos (`AGENTS.md`, `apps/*/AGENTS.md`, `.agents/skills/*/SKILL.md`, `docs/`, `openspec/`, `.github/`, `opencode.json`, `.codex/config.toml`). (revisi�n manual: sin duplicados conflictivos; AGENTS ra�z=reglas, AGENTS por app=espec�ficos, skills=c�mo hacer tareas)
- [x] Revisar `apps/frontend/AGENTS.md` y `apps/backend/AGENTS.md` contra best practices (claridad, alcance, sin duplicados, enlaces a fuente de verdad). (alineados, sin duplicar root)
- [x] Revisar best practices oficiales de OpenAI y Claude para `AGENTS.md`/skills/instrucciones de agentes y aplicar solo lo que encaje en este repo. (aplicado: instrucciones claras/escopadas, progressive disclosure por AGENTS, skills con frontmatter+trigger, comandos concretos, evitar conflictos)
- [x] A�adir `REVIEW.md` con checklist PR/agente y alinear `opencode.json` / `.codex/config.toml`. (revisados; sin cambios riesgosos de config)
- [x] Actualizar `README.md` si hace falta reflejar cambios de harness/gates/comandos/skills. (comandos de verify actualizados)

## 23 - Refinamiento SDD y cierre

- [x] Tarea de refinamiento con SDD: revisar proposal/spec/design/tasks de `002-harness` para eliminar brechas, contradicciones, errores y tareas ambiguas. (tasks actualizadas; gaps restantes marcados expl�citamente)
- [ ] Verificar trazabilidad escenario -> test/check -> evidencia en verify/CI.
- [x] `pnpm verify` en verde tras fases V2 implementadas (A parcial, C, E, F parcial).
- [ ] Cerrar/archivar change 002-harness cuando todo est� verificado (`openspec archive 002-harness`).
