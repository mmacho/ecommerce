# Harness - Especificación

## ADDED Requirements

### Requirement: Cobertura de código visible con umbral mínimo

El backend DEBE medir la cobertura con JaCoCo. El reporte DEBE generarse en `target/site/jacoco`
durante `verify`. El build DEBE fallar si la cobertura de línea del bundle es inferior al 82% (ratchet; nunca bajar).

#### Scenario: Cobertura por debajo del umbral

- **WHEN** `mvn verify` se ejecuta en `apps/backend` y la ratio de línea del bundle es menor al 82%
- **THEN** el goal `jacoco:check` falla
- **AND** el reporte `target/site/jacoco/index.html` existe

### Requirement: Reglas de arquitectura intra-módulo con ArchUnit

El backend DEBE incluir pruebas ArchUnit que conviertan en reglas ejecutables: ningún tipo en un
paquete `*.internal.domain` accede a tipos en paquetes `*.internal.web`; un servicio solo se usa
desde su propio módulo; un controlador no accede a repositorios de otro módulo.

#### Scenario: Dominio accede a web

- **WHEN** un tipo en `com.shopstack.<m>.internal.domain` tiene una dependencia con un tipo en
  `com.shopstack.<n>.internal.web`
- **THEN** la prueba ArchUnit falla, nombrando el origen y el destino

#### Scenario: Servicio usado desde otro módulo

- **WHEN** un tipo de otro módulo tiene una dependencia con un servicio de un módulo distinto
- **THEN** la prueba ArchUnit falla

#### Scenario: Controlador accede a repositorio ajeno

- **WHEN** un controlador de un módulo accede a un repositorio de otro módulo
- **THEN** la prueba ArchUnit falla

### Requirement: Verificación SAST y detección de secretos en CI

El repo DEBE incluir un workflow de CodeQL para el backend Java y Gitleaks. Además, el build
DEBE fallar si existe en `src/main/java` un `System.out`, `System.err` o `printStackTrace`.

#### Scenario: System.out en producción

- **WHEN** un archivo en `apps/backend/src/main/java` contiene `System.out.println`
- **THEN** el gate de verificación falla

#### Scenario: Secret detectada por Gitleaks

- **WHEN** el repo contiene una coincidencia de secret detectada por Gitleaks
- **THEN** el workflow de Gitleaks falla

### Requirement: Orden de ejecución de pruebas de arquitectura

Las clases de pruebas ArchUnit y Modulith DEBEN estar anotadas con `@Order` (valores menores que
las pruebas de comportamiento). `src/test/resources/junit-platform.properties` DEBE configurar
`junit.jupiter.testclass.order.default=org.junit.jupiter.api.ClassOrderer$OrderAnnotation`.

#### Scenario: Orden

- **WHEN** `mvn verify` ejecuta las pruebas
- **THEN** las clases ArchUnit/Modulith (con `@Order` bajo) se ejecutan antes que las de
  comportamiento

### Requirement: Tests baratos para feedback rápido

- Controladores DEBEN tener tests de slice `@WebMvcTest` + MockMvc que no levantan el contexto
  completo ni PostgreSQL.
- Persistencia DEBE tener tests `@DataJpaTest` que reusan el contenedor Testcontainers compartido.
- Reglas de negocio sin dependencias externas DEBEN tener tests unitarios puros (JUnit + AssertJ/Mockito).

#### Scenario: Endpoint de controlador

- **WHEN** se implementa un endpoint HTTP
- **THEN** existe un test `@WebMvcTest` que no requiere PostgreSQL ni levanta el contexto completo

#### Scenario: Consulta de repositorio

- **WHEN** se consulta una entidad directamente
- **THEN** existe un test `@DataJpaTest` que reusa el contenedor compartido

### Requirement: Disciplina TDD en el flujo de trabajo

El flujo de desarrollo DEBE comenzar con un test que falla (red) antes de implementar la
funcionalidad (green). `AGENTS.md` DEBE declarar esta regla.

#### Scenario: Cambio sin test rojo

- **WHEN** se implementa una capacidad nueva
- **THEN** el flujo exige primero un test que falle

### Requirement: Comportamiento observable del usuario

- Un usuario autenticado NO DEBE poder modificar recursos de otro usuario (403/404 y el recurso
  no cambia).
- Las peticiones con reglas de validación violadas DEBEN responder 400 con los errores esperados.

#### Scenario: Recurso de otro usuario

- **WHEN** el usuario A intenta modificar el recurso del usuario B
- **THEN** recibe 403 o 404
- **AND** el recurso de B no cambia

#### Scenario: Validación violada

- **WHEN** se envía una petición con una regla de validación violada (p. ej., cantidad negativa
  en un endpoint que exige cantidad >= 1)
- **THEN** recibe 400 con el error de validación correspondiente

### Requirement: DevTools en desarrollo

`apps/backend/pom.xml` DEBE incluir `spring-boot-devtools` con scope `developmentOnly`.

#### Scenario: Reinicio rápido

- **WHEN** se arranca la app con `./mvnw spring-boot:run`
- **THEN** los cambios en `@RestController`/`@Service` provocan un reinicio rápido sin reiniciar el proceso

### Requirement: Comando único de verificación declarado

`AGENTS.md` DEBE declarar el comando único de verificación (`pnpm verify`) y el comando del
backend (`./mvnw -B -ntp test-compile spotless:check checkstyle:check verify`).

#### Scenario: Consulta al agente

- **WHEN** un agente consulta `AGENTS.md` sobre cuándo está la tarea completa
- **THEN** encuentra el comando único

### Requirement: Hardening del build Maven (Fase A)

El backend DEBE aplicar maven-enforcer-plugin (Java>=25, Maven>=3.9), maven-compiler-plugin explícito (release 25, parameters), git-commit-id-maven-plugin, y configuración de tests con agente Mockito para evitar self-attach. DEBE incluir SpotBugs+FindSecBugs y PMD/CPD con exclusiones justificadas. Tareas lentas (OWASP Dependency-Check, CycloneDX/Trivy) DEBEN ejecutarse por perfil.

#### Scenario: Versiones de runtime incompatibles
- **WHEN** el build se ejecuta con Java o Maven fuera de rango
- **THEN** maven-enforcer-plugin falla con mensaje claro

#### Scenario: Análisis estático de seguridad
- **WHEN** `mvn verify` se ejecuta
- **THEN** SpotBugs/FindSecBugs y PMD se ejecutan según configuración (o perfil) sin falsos positivos no justificados

### Requirement: Formato y estilo (Fase B)

El backend DEBE usar Spotless con Spring Java Format. `var` DEBE estar prohibido por guard de código fuente salvo excepción justificada (`var-ok:`).

#### Scenario: Uso de var sin justificación
- **WHEN** se introduce `var` en código Java sin excepción justificada
- **THEN** el gate de verificación falla

### Requirement: Calidad de código (Fase C)

Lombok, si se usa, DEBE limitarse a anotaciones seguras (`@Slf4j`, `@RequiredArgsConstructor`, getters/setters puntuales); está prohibido en entidades JPA (`@Data/@Value/@Builder/@EqualsAndHashCode/@ToString`). Las Specifications JPA DEBEN usar metamodelo estático en lugar de strings mágicos.

#### Scenario: String mágico en Specification
- **WHEN** se añade una Specification con nombre de campo como string literal
- **THEN** la revisión/convención lo rechaza y se usa el metamodelo generado
