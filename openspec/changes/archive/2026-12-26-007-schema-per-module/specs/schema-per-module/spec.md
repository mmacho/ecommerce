# Especificación - Segregación por esquemas de BD por módulo

## ADDED Requirements

### Requirement: Schema de base de datos por módulo
Cada módulo de ShopStack SHALL ser propietario de su schema de base de datos, y las entidades JPA MUST declarar el schema explícitamente.

#### Scenario: Entidad mapeada a schema de su módulo
- **GIVEN** una entidad del módulo `orders`
- **WHEN** se persiste/lee mediante JPA
- **THEN** la tabla se resuelve en schema `orders` (no en `public`)
- **AND** la anotación `@Table` incluye `schema = "orders"`.

#### Scenario: Módulos con schemas separados
- **WHEN** se inspecciona la base de datos tras las migraciones
- **THEN** existen schemas `identity`, `catalog`, `cart`, `orders`, `payments`, `notifications`, `events`
- **AND** cada tabla de negocio pertenece al schema de su módulo (`web_sessions` y `users` en `identity`).

### Requirement: Outbox de eventos en schema events
La publicación de eventos de Spring Modulith SHALL usar el schema `events`.

#### Scenario: Event publication en schema events
- **GIVEN** la configuración con `hibernate.default_schema=events` (JPA starter) y Flyway como owner del DDL
- **WHEN** la aplicación arranca y publica/gestiona eventos
- **THEN** la tabla de publicación de eventos se ubica en `events`
- **AND** no quedan tablas de outbox nuevas en `public`.

### Requirement: Migraciones Flyway organizadas por módulo
Las migraciones Flyway SHALL organizarse por módulo siguiendo el patrón de Spring Modulith, sin romper historial existente.

#### Scenario: Estructura por módulo
- **WHEN** se revisa `db/migration`
- **THEN** existen carpetas `__root` y carpetas por módulo con tablas (`identity`, `catalog`, `cart`, `orders`, `payments`, `notifications`)
- **AND** las migraciones nuevas de cada módulo se ubican en la carpeta del módulo propietario
- **AND** las migraciones legacy V1-V9 permanecen inmutables en `db/migration/` para preservar historial Flyway.

### Requirement: Migración segura para entornos existentes
La adopción de schemas MUST ser compatible con entornos que ya tienen V1-V9 aplicadas.

#### Scenario: BD existente migra sin perder datos
- **GIVEN** una base de datos con V1-V9 aplicadas y datos en `public`
- **WHEN** se aplica la migración V10 de adopción de schemas
- **THEN** las tablas se mueven al schema correcto
- **AND** los datos se conservan
- **AND** la aplicación arranca con `ddl-auto=validate`.

#### Scenario: BD nueva se crea correctamente
- **GIVEN** una base de datos vacía
- **WHEN** Flyway ejecuta migraciones
- **THEN** se crean schemas y tablas en la ubicación correcta
- **AND** los tests con Testcontainers pasan.

### Requirement: Convención reflejada en configuración agéntica
Los ficheros agénticos y skills MUST reflejar la convención schema-per-module.

#### Scenario: Guías actualizadas
- **WHEN** un agente vaya a crear una entidad o migración
- **THEN** `AGENTS.md`, skills de persistencia/migraciones/modulith y `docs/engineering/agentic-config.md` indican schema por módulo y estructura Flyway por módulo.
