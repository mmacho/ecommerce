# Cambio 007 - Segregación por esquemas de BD por módulo (Spring Modulith)

> Estado: **implemented (pending verification/archive)**. Legacy V1-V9 en `public` preservadas; V10 migra a schemas por módulo.

## Intención
Alinear ShopStack con el patrón de Spring Modulith de **un schema de base de datos por módulo**, mejorando aislamiento, ownership y claridad operativa, sin romper entornos existentes.

## Problema
- Todas las tablas viven en `public` (migraciones Flyway planas `V1..V9`).
- Las entidades JPA no declaran `schema`.
- La publicación de eventos (`event_publication`) está en `public` y se crea manualmente (V3), no en un schema `events` dedicado.
- No hay convención explícita schema-per-module en la configuración agéntica.

## Alcance
- Definir schema por módulo: `identity`, `catalog`, `cart`, `orders`, `payments`, `notifications` + `events`.
- Configurar Spring Modulith event publication en schema `events` (Flyway como única fuente de verdad del DDL; JPA starter usa `hibernate.default_schema=events` porque la entidad Modulith no expone propiedad de schema).
- Añadir migración V10 segura para entornos existentes (Neon/Render/local con datos): crea schemas y mueve tablas.
- Añadir `schema = "<module>"` en `@Table` de todas las entidades.
- Mantener V1-V9 inmutables (historial Flyway intacto).
- Actualizar ficheros agénticos/skills/ADR para reflejar la convención.

## Fuera de alcance
- Cambiar IDs, modelo de dominio o contratos API.
- Reescribir migraciones ya aplicadas (V1-V9).
- Reorganizar físicamente V1-V9 en carpetas por módulo (rompería historial/checksums).
- Habilitar `spring.modulith.runtime.flyway-enabled` (requiere reestructuración completa de historial; follow-up).
- Extraer módulos a servicios separados.
- Eliminar FKs cross-módulo (decisión explícita: mantener).

## Decisiones (confirmadas por implementación)

1. **Nombre de schema de identity:** `identity` (alineado al nombre del módulo y porque también posee `web_sessions`; más preciso que `users`).
2. **FKs cross-schema existentes:** **mantener**. PostgreSQL soporta FKs cross-schema; mover tablas con `ALTER TABLE ... SET SCHEMA ...` preserva las FKs. Eliminarlas es un cambio de integridad mayor sin beneficio funcional ahora. Deuda documentada en ADR.
3. **`event_publication`:** mover a schema `events` mediante **Flyway V10** (fuente de verdad única). Con `spring-modulith-starter-jpa` la entidad no expone propiedad de schema; se usa `hibernate.default_schema=events` (todas las entidades ShopStack declaran schema explícito).
4. **Estrategia de migración en entornos con datos:** **V10 idempotente/segura** (`CREATE SCHEMA IF NOT EXISTS` + `ALTER TABLE ... SET SCHEMA ...`) + ajuste de `event_publication` a `events`. V1-V9 no se tocan. Funciona en BD vacía y en BD con datos.
5. **Estructura Flyway:** V1-V9 permanecen en `db/migration/` (legacy, inmutable). Nuevas migraciones se colocan en `db/migration/<module>/` o `db/migration/__root/`; Flyway (classpath:db/migration) las descubre recursivamente. V10 se ubica en `__root/` por ser cross-cutting.
6. **`spring.modulith.runtime.flyway-enabled`:** **no habilitado**. La integración por módulo de Modulith exige estructura/historial coherente; con V1-V9 legacy planos se mantiene Flyway estándar. Follow-up cuando se consolide historial.

## Diseño (alto nivel)
- `application.yml`:
  - `spring.jpa.properties.hibernate.default_schema: events` (solo para entidad Modulith JPA; entidades ShopStack declaran schema explícito)
  - (no se habilita `schema-initialization` ni `runtime.flyway-enabled`)
- Estructura Flyway:
  - `db/migration/` (legacy V1-V9, inmutable)
  - `db/migration/__root/V10__create_schemas_and_move_tables.sql` (schemas + move)
  - `db/migration/<module>/` (futuras migraciones del módulo)
- Entidades: `@Table(name = "...", schema = "<module>")`.

## Riesgos
- Entornos con datos: V10 mueve tablas; probado con Testcontainers (BD limpia) y diseñado idempotente.
- FKs cross-schema acoplan módulos a nivel DB (deuda aceptada, documentada).
- `event_publication` debe existir en `events` antes de que Modulith la use; V10 lo garantiza.

## Compatibilidad
- Sin cambios de API.
- Migración de BD compatible hacia atrás en despliegue (aditiva/move, sin drop de datos).
