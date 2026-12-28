# Cambio 002 · Harness de verificación e feedback loop

## Why

Dos artículos recientes ([Harness Engineering for Java and Spring Boot Applications](https://www.sivalabs.in/blog/harness-engineering-for-java-and-spring-boot-applications/) y [Accelerating Java and Spring Boot Web App Development with AI Coding Agents](https://codenote.net/en/posts/java-spring-boot-ai-coding-agents-acceleration/))
comparten la misma idea: acelerar el desarrollo con agentes de IA no es elegir el modelo, sino un
arnés de diseño legible, instrucciones unificadas y guardrails ejecutables (formato, límites de
módulo, cobertura, análisis estático, secretos). Este repositorio ya tiene SDD, Spring Modulith,
Spotless+Checkstyle y Testcontainers; este cambio cierra las brechas restantes para que el agente
reciba feedback mecánico en cada iteración, sin que el revisor revise formato ni reglas que el
build ya verifica.

## What Changes

- **JaCoCo** en `apps/backend`: plugin `jacoco-maven-plugin`, reporte en `verify` y umbral
  mínimo del 80% en línea sobre el bundle.
- **ArchUnit**: dependencia y pruebas que convierten las decisiones de arquitectura en reglas
  ejecutables: un paquete `internal.domain` no accede a `internal.web`; un servicio solo se usa
  desde su propio módulo; un controlador no accede a repositorios de otro módulo.
- **CI y gates**: workflow de CodeQL para Java; Gitleaks para secretos; guard que falla si
  `src/main/java` contiene `System.out`, `System.err` o `printStackTrace`.
- **Orden de ejecución**: pruebas de arquitectura (ArchUnit, Modulith) antes que las de
  comportamiento, vía JUnit `@Order` y `junit-platform.properties`.
- **TDD declarado**: `AGENTS.md` fija la regla de red→verde→refactor.
- **Tests baratos**: slices `@WebMvcTest` (controladores) y `@DataJpaTest` (repositorios) que
  reusan el contenedor Testcontainers compartido; tests unitarios puros para reglas sin
  dependencias externas.
- **Comportamiento observable**: autorización (un usuario no modifica recursos ajenos),
  validación de entrada y aislamiento entre usuarios.
- **DevTools** (`developmentOnly`) en the backend para reinicio rápido con `mvn spring-boot:run`.
- **Comando único de verificación** declarado en `AGENTS.md`.
- **Fase A (harness Maven hardening)**: `maven-enforcer-plugin` (Java>=25, Maven>=3.9), `maven-compiler-plugin` explícito (release/parameters), `maven-dependency-plugin` + surefire/failsafe `argLine` para agente Mockito (elimina self-attach warning), `git-commit-id-maven-plugin`, `spotbugs-maven-plugin`+`findsecbugs`, `maven-pmd-plugin` (CPD), `maven-failsafe-plugin` para `*IT`, perfiles `m2e` (Eclipse lifecycle mapping), `local-owasp` (dependency-check) y `local-sbom` (CycloneDX SBOM; Trivy externo opcional). Plugins de gestión (`versions-maven-plugin`, `build-helper-maven-plugin`) declarados sin atar a `verify`.
- **Fase B (formato/estilo)**: migrar Spotless de `google-java-format` a **Spring Java Format** (commit aislado de reformateo) y prohibir `var` (salvo excepción justificada y documentada/suprimida).
- **Fase C (calidad de código)**: Lombok **limitado** (`@Slf4j`, `@RequiredArgsConstructor`, getters/setters puntuales; prohibido `@Data/@Value/@Builder/@EqualsAndHashCode/@ToString` en entidades JPA) y JPA metamodel (Hibernate JPA static metamodel) para reemplazar strings mágicos en Specifications.
- **Fase D (config agentica)**: revisar AGENTS/skills/configs frente a best practices Codex/Claude y artículos de referencia; adelgazar AGENTS a índice enrutable, validar skills con skill-creator, añadir `REVIEW.md` y alinear `opencode.json`/`.codex/config.toml`.
- **Fase E (frontend equivalente)**: trasladar mejoras al frontend (gates, reglas ESLint/TS estrictas, no-`any`/estilo, skills Angular best practices). Referencias: https://angular.dev/ai/agent-skills, https://angular.dev/assets/context/best-practices.md, https://angular.dev/ai/develop-with-ai.

Tareas opcionales (desactivadas por defecto): BootUI (evidencia en runtime) y MCP de Spring AI
para la aplicación.

## Capacidades afectadas

| Capacidad | Spec |
| --- | --- |
| Harness de verificación | `specs/harness/spec.md` |

## Impacto

- **Backend**: `apps/backend/pom.xml` (plugins jacoco, archunit; dependencia devtools); nuevo
  test ArchUnit; `src/test/resources/junit-platform.properties`.
- **CI**: `.github/workflows/ci-backend.yml` (CodeQL, Gitleaks); nuevo workflow opcional para
  SonarQube/BootUI.
- **Docs**: `AGENTS.md` (regla TDD, comando único, reglas de seguridad); `README.md`
  (sección testing).
- **Frontend**: sin cambios.
- **E2E**: sin cambios.

## Fuera de alcance (deliberadamente)

- Taikai: no se adopta (ver diseño).
- Cambio de formatter: se mantiene Spotless + google-java-format.
- Spring AI MCP y BootUI: tareas opcionales, desactivadas por defecto.
- SonarQube: opcional, se deja fuera salvo validación local.

## Riesgos y mitigación

| Riesgo | Mitigación |
| --- | --- |
| El umbral del 80% de línea puede romper el build actual | Medir primero; ajustar el umbral solo con ADR |
| Reglas ArchUnit pueden ser demasiado rígidas | Se añaden una por tarea, verificando que pasan con el código actual |
| CodeQL/Semgrep sobrepatrones con las intenciones del repo (`permitAll`, `csrf disable`) | Exclusiones explícitas o documentación de reglas de seguridad |

## Criterio de aceptación

- `pnpm verify` en verde con JaCoCo ≥ 80% de línea y ArchUnit sin violaciones.
- El comando único de verificación está declarado en `AGENTS.md`.
- No hay `System.out`/`System.err`/`printStackTrace` en `src/main/java`.
- Las pruebas de arquitectura se ejecutan antes que las de comportamiento.

## Follow-up improvements (backlog, revisar 1 a 1)

> No cerrar/archivar 02-harness hasta revisar estos puntos.

### P0 - Paridad CI/local (confianza del harness)
- [ ] CI backend: cambiar .github/workflows/ci-backend.yml a ./mvnw -B -ntp verify (o equivalente a pnpm verify backend) para que CI ejecute JaCoCo check, SpotBugs+FindSecBugs, PMD y failsafe IT; mantener artifact openapi.json.
- [ ] CI frontend: añadir ormat:check y 
g test --watch=false --coverage en .github/workflows/ci-frontend.yml para que los coverageThresholds sean gate real en CI.
- [ ] scripts/verify-all.mjs: ejecutar tests frontend con --coverage (no solo --watch=false) para aplicar umbrales en el gate local.
- [ ] Normalizar versiones/pinning de actions en workflows (checkout/setup-java/setup-node/upload-artifact/codeql/trivy). Definir política explícita: majors coherentes o SHA pinning, y aplicarla de forma uniforme. Corregir nombres con mojibake (CI - ...).

### P1 - Robustez técnica
- [ ] Añadir spring-boot-maven-plugin goal build-info (junto a git-commit-id) para exponer build info en actuator.
- [ ] Completar GlobalExceptionHandler: MissingServletRequestParameterException, NoResourceFoundException (404), HttpRequestMethodNotSupportedException (405), HttpMediaTypeNotSupportedException (415), ConstraintViolationException (400), AccessDeniedException (403) con ProblemDetail estable.
- [ ] Observabilidad (tracing real mínimo): Micrometer Tracing + bridge OTel, sampling por env, 	raceId/spanId reales en logs; exporter OTLP opcional/apagado por defecto (no usar OTLP para logs; ver 005 para OpenSearch).
- [ ] PIT: cuando el scope sea estable, evaluar failWhenNoMutations=true y mutators explícitos; mantener perfil aislado.

### P2 - Mejora de harness
- [ ] Maven Enforcer: evaluar banDuplicatePomDependencyVersions / requireUpperBoundDeps (solo si no añade ruido).
- [ ] Evaluar plugin forbiddenapis (bytecode/API) para reforzar guardrails (System.out/err, printStackTrace, Thread.sleep) con menos falsos positivos.
- [ ] Publicar artifacts CI útiles: 	arget/site/jacoco, reportes surefire/failsafe, frontend coverage.
- [ ] Añadir validación automática de skills en CI (frontmatter 
ame/description, nombre=carpeta, sin BOM/encoding rota).
- [ ] Limpiar mojibake en labels de scripts/verify-all.mjs y nombres de workflows.
- [ ] Revisar drift de texto en AGENTS/docs (ej. umbral JaCoCo mencionado como 80% en algún punto histórico) y mantener una sola fuente.
- [ ] Documentar convención de formato: Spring Java Format (Java) + Spotless sortPom (POM) como decisión intencional.
- [ ] Añadir política de actualización de dependencias (Renovate/Dependabot) y flujo de revisión periódica.
- [ ] Añadir scripts frontend de conveniencia: 	est:coverage (y opcional erify) alineados con CI/verify-all.


## Auditoría pendiente (versiones / best practices / skills) — para revisar antes de cerrar 002

### A. Versiones backend (Maven Central / Spring)
- [ ] spring-javaformat 0.0.47 -> 0.0.48 (plugin + checkstyle module).
- [ ] spotbugs-maven-plugin 4.9.4.0 -> 4.10.5.0 (validar compat config/report).
- [ ] springdoc-openapi-starter-webmvc-ui 3.3.0 -> 3.3.1.
- [ ] maven-enforcer-plugin 3.6.1 -> 3.7.0.
- [ ] build-helper-maven-plugin 3.6.1 -> 3.9.0.
- [ ] versions-maven-plugin 2.18.0 -> 2.26.0.
- [ ] cyclonedx-maven-plugin 2.9.1 -> 2.9.3.
- [ ] dependency-check-maven 12.1.3 -> 13.1.0 (major: revisar breaking/config).
- [ ] git-commit-id-maven-plugin 9.0.2 -> 10.1.1 (major: revisar breaking/config; coordenar con spring-boot build-info).
- [ ] surefire/failsafe: evaluar override explícito a 3.7.0 solo si aporta fix; mantener alineado con Boot parent.
- [ ] NO subir maven-compiler-plugin a 4.0.0-beta-5 (beta).
- [ ] Confirmados al día: Spring Boot 4.2.1, Spring Modulith 2.2.0, Spring AI 2.1.1, JaCoCo 0.8.16, ArchUnit 1.5.1, PIT 1.31.1, Error Prone 2.54.0, NullAway 0.14.4, Checkstyle 14.5.0, PMD 3.28.0.

### B. Versiones frontend / e2e
- [ ] Angular @angular/* 22.3.0 -> 22.3.4 (patch) y CLI/build alineados.
- [ ] Alinear vitest a ^5.1.2 (coherente con @vitest/coverage-v8 ya en 5.1.2).
- [ ] @playwright/test 1.58.2 -> 1.66.1 (revisar changelog).
- [ ] TypeScript: mantener ~6.0.2 por compatibilidad Angular 22 (npm latest 7.1.2; no subir sin validar compat).
- [ ] Revisar eslint/jsdom/openapi-typescript en la misma pasada.

### C. Best practices harness (backend)
- [ ] SpotBugs/FindSecBugs: revisar effort/threshold/excludes; documentar que FindBugs-maven-plugin está obsoleto (usamos SpotBugs). Ref: https://spotbugs.github.io/spotbugs-maven-plugin/
- [ ] Error Prone + NullAway: integrado (NullAway WARN). Limpiar avisos y promover a ERROR por paquetes.
- [ ] PMD: evaluar ampliar ruleset con reglas de valor (evitar ruido).
- [ ] JaCoCo: revisar exclusiones justificadas; considerar ratchet por paquete crítico.
- [ ] PIT: failWhenNoMutations=true + mutators explícitos cuando scope estable.
- [ ] Surefire/Failsafe: revisar forkCount/reuseForks/trimStackTrace/reporting para CI.

### D. Best practices harness (frontend/e2e)
- [ ] Vitest: config coverage/thresholds como gate real (ya aplicado), revisar excludes justificados.
- [ ] Playwright: revisar webServer, retries CI, trace/screenshot/video on-failure, aislamiento, projects. Refs: https://playwright.dev/docs/test-agents, https://docs.currents.dev/ai/agent-skills/agent-skill-playwright-best-practices
- [ ] A11y: mantener smoke axe; ampliar cobertura de flujos críticos.

### E. Skills (custom vs oficiales)
- [ ] frontend-angular-feature: alinear con Angular official best-practices/skills (https://angular.dev/ai/develop-with-ai, https://angular.dev/assets/context/best-practices.md, https://angular.dev/ai/agent-skills). Mantener custom con reglas del repo.
- [ ] qa-e2e: incorporar checklist Playwright best practices (locators semánticos, aislamiento, webServer, traces) sin duplicar.
- [ ] backend-spring-boot/testing/maven-quality-gate: enlazar prácticas oficiales (Spring Boot, Surefire/Failsafe, SpotBugs, Error Prone, JaCoCo).
- [ ] Evaluar añadir skills oficiales instalables (Angular, Playwright) como baseline externa; evitar duplicación (custom = delta del repo).
### Criterio de cierre de estos follow-ups
- Cada ítem se cierra solo con evidencia (test/check/CI run o diff verificable) y se marca en tasks.
- 02-harness no se archiva hasta cerrar o descartar explícitamente los P0.