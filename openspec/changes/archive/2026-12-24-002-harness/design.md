# Diseño · Harness de verificación e feedback loop

## Contexto

El repo ya tiene: SDD (OpenSpec), Spring Modulith 2 (`ApplicationModules.verify()` en
`ShopModularityTests`), Spotless (google-java-format) + Checkstyle, Testcontainers con un
PostgreSQL compartido por JVM (`TestcontainersConfiguration` + `@ServiceConnection`), tests de
módulo (`@ApplicationModuleTest`), flujos completos (`@SpringBootTest(RANDOM_PORT)`) y un comando
único de verificación (`pnpm verify`). El artículo de SivaLabs aporta: agentes Skills son
guidelines, no reglas; la regla de oro es "if a guideline matters, turn it into an executable
check". Los artículos recientes añaden JaCoCo, ArchUnit, CodeQL/Gitleaks, orden de pruebas de
arquitectura primero, tests baratos y TDD.

Restricciones:

- Maven (no Gradle): los equivalents de Gradle deben traducirse a plugins de Maven.
- Formato: se mantiene Spotless + google-java-format (ver respuesta a la pregunta sobre Spring
  Java Format).
- El repo es "agnóstico": nada puede depender de Claude Code; todo debe expresarse en AGENTS.md,
  .agents/skills, opencode.json y .codex/config.toml.

## Decisiones

### D1 · JaCoCo con umbral del 80% en línea

**Decisión**: plugin `jacoco-maven-plugin` (`prepare-agent`, goals `report` y `check` ligados al
phase `verify`). Regla: `BUNDLE` → `LINE` → `COVEREDRATIO ≥ 0.80`.

**Alternativas**: (1) no medir; (2) medir sin umbral; (3) SonarQube solo. Rechazados: (1) deja
la cobertura invisible para el agente; (2) solo informa, no protege; (3) añade una dependencia
de infra externa para algo verificable en el build.

**Trade-off**: el umbral puede romper `verify` hasta que se añadan tests de cobertura; se
mide primero y el umbral se ajusta solo con ADR.

**Failure mode**: umbral demasiado alto frena el desarrollo. Mitigación: medir la cobertura
actual antes de fijar el umbral definitivo.

### D2 · ArchUnit para las decisiones intra-módulo

**Decisión**: dependencia `com.tngtech.archunit:archunit-junit5` y una clase de prueba
(`ArchUnitTests`) con reglas: ningún tipo en `*.internal.domain` accede a `*.internal.web`;
un servicio solo se usa desde su propio módulo; un controlador no accede a repositorios de
otro módulo.

**Alternativas**: (1) solo `ApplicationModules.verify()` (cubre límites entre módulos, no las
reglas intra-módulo); (2) reglas solo en AGENTS.md. Rechazado: (2) no es ejecutable.

**Trade-off**: tres reglas fijas; se añaden una por tarea y se verifica que pasan con el código
actual.

### D3 · CodeQL + Gitleaks; Semgrep solo si se justifica

**Decisión**: workflow de CodeQL (Java) y workflow de Gitleaks en CI. Semgrep se deja fuera por
ahora: sus reglas de Spring (`csrf().disable()`, `permitAll()`) chocan con intenciones del repo
(stateless JWT ⇒ csrf disabled; permitAll solo en endpoints públicos documentados), así que
requerirían exclusiones frágiles.

**Alternativas**: (1) Semgrep desde el día uno; (2) solo CodeQL. Rechazados: (1) por el
choque con las intenciones y la suscripción (Semgrep tiene free tier limitado).

**Trade-off**: no hay análisis de "code smells" de Semgrep; se cubre con Spotless+Checkstyle
(ya existentes) y JaCoCo.

### D4 · Orden de ejecución: pruebas de arquitectura primero

**Decisión**: `src/test/resources/junit-platform.properties` con
`junit.jupiter.testclass.order.default=org.junit.jupiter.api.ClassOrderer$OrderAnnotation`,
y `@Order` en las clases ArchUnit/Modulith (valores menores que las de comportamiento).

**Alternativas**: (1) no ordenar; (2) ordenar todo por nombre. Rechazado: (2) no refleja la
intención.

**Trade-off**: el orden no coordina ejecuciones paralelas; se complementa con feedback por tarea.

### D5 · Tests baratos

**Decisión**: slices `@WebMvcTest` + MockMvc para controladores, `@DataJpaTest` para
persistencia (reusando el contenedor Testcontainers compartido) y tests unitarios puros para
reglas sin dependencias externas.

**Alternativas**: (1) todo `@SpringBootTest`; (2) tests solo de módulo. Rechazado: (1) hace el
feedback lento y desperdicia el Testcontainers compartido.

### D6 · Disciplina TDD en AGENTS.md

**Decisión**: declarar en `AGENTS.md` que el flujo de un cambio comienza con un test rojo,
luego la implementación verde y refactor.

**Alternativas**: (1) confiar en SDD; (2) nada. Rechazado: (1) SDD exige el test, pero no lo
ordena en el flujo de iteración.

### D7 · DevTools con scope `developmentOnly`

**Decisión**: `spring-boot-devtools` en `apps/backend/pom.xml` con scope `developmentOnly`.

**Alternativas**: (1) sin devtools; (2) scope `runtime`. Rechazado: (2) no permite el
reinicio con `mvn spring-boot:run`.

### D8 · Se descartan Taikai, BootUI, Spring AI MCP y SonarQube por ahora (con matices)

**Decisión**: Taikai no se adopta (ver pregunta abierta: opinión). BootUI y Spring AI MCP se
dejan como tareas opcionales desactivadas por defecto (`BOOTUI_ENABLED:off`,
`BOOTUI_MCP_ENABLED:off`). SonarQube se deja fuera salvo validación local.

**Alternativas**: (1) adoptar Taikai como capa DSL sobre ArchUnit; (2) adoptar BootUI/Spring
AI MCP de inmediato. Rechazados: (1) por opiniones de convenciones que chocarían con el
estilo actual y la filosofía de ADR explícitos; (2) por riesgo de compatibilidad con Boot 4.2
(Spring AI) y por no ser necesario para el objetivo de feedback loop.

**Nota de compatibilidad (2026-12-24, verificada)**: el riesgo de compatibilidad queda resuelto
para la línea 2.1.x. El proyecto usa Spring Boot `4.2.1` y Java `25`; Spring AI `2.1.x` requiere
Java 17+ y Spring Boot `4.2.x` (fuente: Spring AI Reference 2.1.1, "Project Setup"). La versión
estable más reciente en Maven Central es `org.springframework.ai:spring-ai-bom:2.1.1`. Para un
MCP server WebMVC el starter es `spring-ai-starter-mcp-server-webmvc` (protocolo `STREAMABLE`).
La integración sigue siendo opcional y debe hacerse con alcance acotado (tools read-only, feature
flag `shopstack.mcp.enabled=false`, endpoint no público por defecto) y ADR de seguridad.

### D9 · Formato: Spotless + Spring Java Format (reemplaza google-java-format)

**Decisión**: migrar Spotless de `google-java-format` a **Spring Java Format** (Spring Java Format para Spotless). Commit aislado de reformateo.
**Riesgo**: diff masivo/blame noise. Mitigación: commit único mecánico `style: apply spring-javaformat`.

### D10 · `var` prohibido salvo excepción justificada

**Decisión**: prohibir `var` en Java (main y test) mediante regla Checkstyle; excepciones solo con supresión local justificada.
**Riesgo**: fricción en refactors. Mitigación: 8 usos actuales, migración trivial.

### D11 · Lombok limitado

**Decisión**: permitir solo `@Slf4j`, `@RequiredArgsConstructor`, `@Getter/@Setter` puntuales; prohibidos `@Data`, `@Value`, `@Builder`, `@EqualsAndHashCode`, `@ToString` en entidades JPA. DTOs siguen siendo records.
**Riesgo**: mal uso en JPA. Mitigación: convención documentada + revisión.

### D12 · JPA static metamodel

**Decisión**: usar metamodelo JPA generado (Hibernate processor) en Specifications para eliminar strings mágicos.
**Riesgo**: configuración de annotation processor/IDE. Mitigación: maven-compiler-plugin configura processor; perfil m2e.

### D13 · Hardening Maven (Fase A)

**Decisión**: enforcer, compiler explícito, surefire/failsafe+mockito-agent, git-commit-id, spotbugs+findsecbugs, pmd/cpd, perfiles m2e/local-owasp/local-sbom.
**Riesgo**: falsos positivos (SpotBugs/PMD/OWASP). Mitigación: exclusiones explícitas, perfiles para tareas lentas.

## Anti-vibe-coding (checklist)

- ¿Qué alternativas rechacé y por qué? D1-D8.
- ¿Cuál es el failure mode de cada elección? D1 (umbral alto), D3 (sobrepatrones).
- ¿Qué medir en producción? Cobertura (JaCoCo), ausencia de violaciones ArchUnit/Modulith,
  tiempo de build (feedback loop).
- ¿Qué parte es simplificación de aprendizaje vs producción-ready? D7 (devtools) y D4
  (orden de pruebas) son produccionables sin riesgo; el umbral del 80% (D1) requiere medición
  previa.

## Riesgos generales

| Riesgo | Mitigación |
| --- | --- |
| El umbral del 80% de línea puede romper `verify` | Medir primero; ajustar solo con ADR |
| Reglas ArchUnit demasiado rígidas | Añadir una por tarea, verificar contra el código actual |
| CodeQL/Semgrep sobrepatrones con intenciones del repo | Exclusiones explícitas o documentación de reglas de seguridad |
| Tests baratos no cubren comportamiento | Los flujos de integración existentes (saga, concurrencia) siguen siendo obligatorios |
