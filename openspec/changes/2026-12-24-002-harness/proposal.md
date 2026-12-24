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
