# Tareas - 007 Segregación por esquemas de BD por módulo

## 0 - Especificación / decisiones
- [x] Analizar patrón de referencia (Siva Spring Modular Monolith).
- [x] Redactar proposal/design/spec del change.
- [x] Confirmar nombre de schema para identity (`identity`) — alineado al módulo y cubre `web_sessions`.
- [x] Decisi?n revisada: **eliminar FKs cross-m?dulo** (V11). Mantener solo FKs intra-m?dulo. Referencias cross-m?dulo = UUID validados por API/app.
- [x] Confirmar estrategia para `event_publication`: mover a schema `events` vía Flyway V10; Flyway owner. JPA starter usa `hibernate.default_schema=events` (entidad Modulith sin schema explícito).
- [x] Confirmar estrategia de migración para BD existentes: V10 idempotente (`CREATE SCHEMA IF NOT EXISTS` + `ALTER TABLE ... SET SCHEMA`), V1-V9 inmutables.

## 1 - Actualizar ficheros agénticos (primero)
- [x] Actualizar `AGENTS.md` y `apps/backend/AGENTS.md` con convención schema-per-module.
- [x] Actualizar `docs/engineering/agentic-config.md`.
- [x] Actualizar skills: `backend-db-migrations`, `backend-persistence`, `backend-modular-architecture`.
- [x] A?adir/actualizar ADR con decisi?n y trade-offs (incluye cambio a eliminaci?n de FKs cross-m?dulo en V11).

## 2 - Configuración Spring/Flyway/Modulith
- [x] Configurar event publication en schema `events` (`hibernate.default_schema=events` para JPA starter; Flyway owner).
- [x] Mantener `schema-initialization.enabled=false` (default, Flyway single source of truth).
- [x] No habilitar `spring.modulith.runtime.flyway-enabled` (legacy V1-V9 flat; follow-up).
- [x] Ajustar `application-test.yml` comentario/config acorde.

## 3 - Migraciones de base de datos
- [x] Crear estructura `db/migration/__root` y `db/migration/<module>` (identity/catalog/cart/orders/payments/notifications).
- [x] Añadir V10 en `__root/` para crear schemas y mover tablas existentes.
- [x] Mover/gestionar `event_publication` al schema `events` en V10.
- [x] Mantener semilla de catálogo (V2) inmutable; ubicación legacy preservada.

## 4 - Código Java
- [x] Añadir `schema="..."` a todas las entidades `@Table` (incl. `WebSession`).
- [x] Revisar queries nativas/SQL hardcodeado (no hay uso que rompa; JPQL usa entidades).
- [x] Revisar tests afectados por rutas Flyway/schema.

## 5 - Verificación
- [x] Tests de módulo/integración con Testcontainers en BD limpia (vía `pnpm verify`).
- [ ] Verificar smoke en BD existente-migrada (tablas en schema correcto) — requiere entorno con datos.
- [x] `pnpm verify` verde.
- [ ] Actualizar/archivar change (cuando se haga merge/aceptación).
