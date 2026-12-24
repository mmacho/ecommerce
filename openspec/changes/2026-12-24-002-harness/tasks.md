# Tareas · Harness de verificación e feedback loop

## 0 · Descubrimiento y especificación

- [ ] Escribir `proposal.md` con impacto y fuera de alcance.
- [ ] Escribir la spec delta en `specs/harness/spec.md` con requisitos SHALL y escenarios.
- [ ] Documentar decisiones, alternativas y trade-offs en `design.md`.
- [ ] Registrar ADRs en `docs/adr/` para las decisiones con consecuencias de largo plazo.

## 1 · JaCoCo

- [ ] Añadir `jacoco-maven-plugin` en `apps/backend/pom.xml`: `prepare-agent`, goals
      `report` y `check` ligados al phase `verify`, regla `BUNDLE/LINE/COVEREDRATIO ≥ 0.80`.
- [ ] Verificar que `mvn verify` genera `target/site/jacoco` y que el check falla bajo el
      umbral.

## 2 · ArchUnit

- [ ] Añadir la dependencia `com.tngtech.archunit:archunit-junit5`.
- [ ] Crear la clase de pruebas ArchUnit con las reglas: `internal.domain` no accede a
      `internal.web`; un servicio solo se usa desde su propio módulo; un controlador no accede
      a repositorios de otro módulo.

## 3 · CI y gates

- [ ] Añadir workflow de CodeQL para Java en `.github/workflows/`.
- [ ] Añadir workflow de Gitleaks.
- [ ] Añadir el guard de `System.out` / `System.err` / `printStackTrace` en
      `src/main/java` (test de escaneo de fuente o Semgrep con reglas mínimas).
- [ ] Documentar en `AGENTS.md` las reglas de seguridad (endpoints públicos permitidos,
      `csrf().disable()` justificado por stateless JWT).

## 4 · Orden de pruebas de arquitectura

- [ ] Crear `apps/backend/src/test/resources/junit-platform.properties` con
      `junit.jupiter.testclass.order.default=org.junit.jupiter.api.ClassOrderer$OrderAnnotation`.
- [ ] Anotar con `@Order` las clases ArchUnit y Modulith (valores menores que las de
      comportamiento).

## 5 · Disciplina TDD

- [ ] Declarar en `AGENTS.md` la regla: el flujo de un cambio comienza con un test rojo,
      luego verde y refactor.

## 6 · Tests baratos

- [ ] Tests `@WebMvcTest` + MockMvc para los controladores (sin levantar el contexto ni
      PostgreSQL).
- [ ] Tests `@DataJpaTest` para la persistencia, reutilizando el contenedor Testcontainers
      compartido.
- [ ] Tests unitarios puros (JUnit + AssertJ/Mockito) para reglas sin dependencias externas.

## 7 · Comportamiento observable

- [ ] Test: un usuario autenticado no puede modificar recursos de otro usuario (403/404 y el
      recurso no cambia).
- [ ] Tests de validación: entradas que violan reglas de validación reciben 400 con el error
      esperado.

## 8 · DevTools

- [ ] Añadir `spring-boot-devtools` con scope `developmentOnly` en `apps/backend/pom.xml`.

## 9 · Comando único de verificación

- [ ] Declarar en `AGENTS.md` el comando único (`pnpm verify`) y el comando del backend
      (`./mvnw -B -ntp test-compile spotless:check checkstyle:check test`).

## 10 · Opcionales (fuera por defecto)

- [x] BootUI: starter `com.julien-dubois.bootui:bootui-spring-boot-starter` con
      `bootui.enabled=${BOOTUI_ENABLED:off}`, `bootui.mcp.enabled=${BOOTUI_MCP_ENABLED:off}`,
      y reglas de diagnóstico ampliadas:
      `bootui.rule.duplicated.beans` (true) y
      `bootui.rule.circular.dependencies` (false, overridable via system props).
      Funciona como linter/runtime analysis similar a cómo un plugin de maven detecta
      errores y los corrige.
- [x] MCP de Spring AI para la aplicación (verificar compatibilidad Spring AI con Boot 4.2
      antes de implementar).
  - Compatibilidad verificada (2026-12-24, docs oficiales + Maven Central):
    - Proyecto: Spring Boot `4.2.1`, Java `25` (`apps/backend/pom.xml`).
    - Spring AI `2.1.x` requiere Java 17+ y Spring Boot `4.2.x` (compatible). Fuente: Spring AI reference "Project Setup" (2.1.1).
    - Versión estable más reciente en Maven Central: `org.springframework.ai:spring-ai-bom:2.1.1` (línea 2.0.x es para Boot 4.1.x; 1.1.x para Boot 3.5.x).
    - Starter MCP server WebMVC disponible: `spring-ai-starter-mcp-server-webmvc` (config `spring.ai.mcp.server.protocol=STREAMABLE`).
  - Implementado (2026-12-24): MCP server read-only (catalog `searchProducts`/`getProductDetails`), `shopstack.mcp.enabled=false` por defecto, `/mcp` requiere JWT auth, ADR `0011-spring-ai-mcp-server.md`. Tests: `CatalogMcpToolsTest` (unit) + `McpServerSecurityTests` (integration).

## 11 · Verificación y cierre

- [ ] `pnpm verify` en verde (Spotless, Checkstyle, Modulith, JaCoCo ≥ 80%, ArchUnit, tests).
- [ ] Tasks marcados solo cuando el escenario correspondiente está cubierto.
- [ ] `openspec archive 002-harness`.

## 12 · Fase A - Hardening Maven (harness)

- [ ] `maven-enforcer-plugin`: Java >= 25, Maven >= 3.9.
- [ ] `maven-compiler-plugin` explícito (`release` 25, `parameters=true`).
- [ ] `maven-dependency-plugin` + surefire/failsafe `argLine` con Mockito agent (sin self-attach warning).
- [ ] `maven-failsafe-plugin` configurado para `*IT` (convención).
- [ ] `git-commit-id-maven-plugin` (info de build/commit).
- [ ] `spotbugs-maven-plugin` + `findsecbugs-plugin` (con exclusiones justificadas).
- [ ] `maven-pmd-plugin` (CPD/duplicación) con umbral razonable.
- [ ] Perfiles: `m2e` (ignorar checkstyle/spotless en Eclipse), `local-owasp` (dependency-check), `local-sbom` (CycloneDX + Trivy opcional).
- [ ] Plugins de gestión declarados: `versions-maven-plugin`, `build-helper-maven-plugin`.

## 13 · Fase B - Formato y estilo

- [ ] Migrar Spotless de google-java-format a Spring Java Format (commit aislado de reformateo).
- [ ] Prohibir `var` (Checkstyle); permitir solo excepción justificada documentada/suprimida.
- [ ] Refactor de usos existentes de `var` (8 usos detectados).

## 14 · Fase C - Código

- [ ] Lombok limitado (`@Slf4j`, `@RequiredArgsConstructor`, getters/setters puntuales; prohibido en entidades JPA `@Data/@Value/@Builder/@EqualsAndHashCode/@ToString`).
- [ ] JPA static metamodel para Specifications (eliminar strings mágicos como `"name"`).

## 15 · Fase D - Config agentica

- [ ] Revisar AGENTS/skills/configs contra best practices Codex/Claude y artículos de referencia.
- [ ] Adelgazar AGENTS a índice enrutable; mover detalle a docs por tema.
- [ ] Validar skills con skill-creator y corregir estructura/frontmatter.
- [ ] Añadir `REVIEW.md` y alinear `opencode.json`/`.codex/config.toml`.

## 16 · Fase E - Frontend equivalente

- [ ] Trasladar mejoras equivalentes al frontend (gates, reglas lint/TS estrictas, no-`any`, skills Angular best practices).
- [ ] Alinear con referencias oficiales: https://angular.dev/ai/agent-skills, https://angular.dev/assets/context/best-practices.md, https://angular.dev/ai/develop-with-ai.
