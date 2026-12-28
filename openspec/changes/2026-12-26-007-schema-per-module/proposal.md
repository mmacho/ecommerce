> Estado: **planned / not started**; esquema sigue en `public` (Flyway V1–V7).

﻿# Cambio 007 - Segregación por esquemas de BD por módulo (Spring Modulith)

## Intención
Alinear ShopStack con el patrón de Spring Modulith de **un schema de base de datos por módulo** (estilo `sivalabs/spring-modular-monolith`), mejorando aislamiento, ownership y claridad operativa.

## Problema
- Todas las tablas viven en `public` (migraciones Flyway planas `V1..V5`).
- Las entidades JPA no declaran `schema`.
- La publicación de eventos (`event_publication`) está en `public` y se crea manualmente (V3), no en un schema `events` dedicado.
- La configuración no usa integración Modulith+Flyway por módulo.

## Alcance
- Definir schema por módulo: `identity`, `catalog`, `cart`, `orders`, `payments`, `notifications` + `events`.
- Configurar Spring Modulith events JDBC en schema `events`.
- Configurar integración Flyway/Modulith para migraciones por módulo (`db/migration/__root` + `db/migration/<module>`).
- Añadir `schema = "<module>"` en `@Table` de todas las entidades.
- Plan de migración seguro para entornos existentes (Neon/Render/local con datos).
- Actualizar ficheros agénticos/skills para reflejar la convención.

## Fuera de alcance
- Cambiar IDs, modelo de dominio o contratos API.
- Reescribir migraciones ya aplicadas (V1-V5).
- Extraer módulos a servicios separados.

## Decisiones a confirmar
1. **Nombre de schema de identity:** `identity` (alineado al módulo) vs `users` (alineado al ejemplo).
2. **FKs cross-schema existentes:** mantener FKs SQL cross-módulo (pragmático) vs eliminarlas (aislamiento puro; integridad solo por aplicación). Hoy existen: `carts.user_id->users`, `orders.user_id->users`, `cart_items.product_id->products`, `payment_intents.order_id->orders`.
3. **`event_publication`:** mover a schema `events` gestionado por Modulith (`schema-initialization.enabled=true`) vs mantener creación versionada manualmente.
4. **Estrategia de migración en entornos con datos:** migración V6 de movimiento (`ALTER TABLE ... SET SCHEMA ...`) + ajuste de historial/ubicaciones Flyway.

## Diseño propuesto (alto nivel)
- `application.yml`:
  - `spring.modulith.events.jdbc.schema: events`
  - `spring.modulith.events.jdbc.schema-initialization.enabled: true`
  - `spring.modulith.runtime.flyway-enabled: true`
- Estructura Flyway:
  - `db/migration/__root/` (schemas base/extensiones; p.ej. `events`, `pg_trgm`)
  - `db/migration/<module>/` (schema + tablas del módulo)
- Entidades: `@Table(name = "...", schema = "<module>")`.

## Riesgos
- Entornos con datos (Neon/Render): reubicar tablas y event publication requiere migración cuidadosa.
- FKs cross-schema acoplan módulos a nivel DB.
- Cambiar rutas Flyway puede afectar checksums/historial si no se planifica.

## Compatibilidad
- Sin cambios de API.
- Requiere migración de BD compatible hacia atrás en el plan de despliegue.
