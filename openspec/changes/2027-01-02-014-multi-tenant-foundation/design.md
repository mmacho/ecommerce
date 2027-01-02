# Design

## Context
Estado actual (single-tenant):
- `identity.users` tiene `email` ��nico global y no existe concepto de tenant; `CurrentUser` = `{id,email,role}` derivado de JWT.
- Seguridad: JWT HS256 interno + OIDC/M2M opcional + BFF cookie session (`identity.web_sessions`) con CSRF. Los endpoints p��blicos son auth/health/docs/catalog GET/webhook.
- Datos de negocio (`catalog/cart/orders/payments/notifications`) no tienen `tenant_id`; varias unicidades son globales (slug producto/categor��a, idempotency de order/payment, cart por user).
- Arquitectura: monolito modular Spring Modulith, schema-per-module (ADR-0016), Flyway due��o del DDL, sin FKs cross-module (V11), eventos/outbox.

Objetivo del change: soportar dos ecommerces distintos con aislamiento total, empezando por la base (tenant + identity + contexto de seguridad) sin romper la modularidad ni implementar a��n el aislamiento de todos los m��dulos de negocio.

## Decision
Adoptar **multi-tenancy row-level** en un solo despliegue/DB (shared schema) con `tenant_id` como discriminador obligatorio.

### D1. Modelo de tenant
- Nueva tabla de plataforma `tenants` (schema `identity` o `platform` seg��n ubicaci��n final del m��dulo; la decisi��n de m��dulo se fija en implementaci��n, pero el contrato es estable): `id UUID`, `slug` (��nico), `name`, `status`, `primary_host` (��nico, nullable en dev), `created_at`.
- `TenantId` como valor expl��cito (UUID). No se usan IDs secuenciales.
- Datos existentes se backfillean a un tenant `default` en la migraci��n de adopci��n.

### D2. Resoluci��n y propagaci��n de contexto
- `TenantResolver` (filtro web) resuelve tenant por:
  1. **Host** (`Host`/`X-Forwarded-Host`) comparado con `tenants.primary_host` (camino principal para storefront p��blico y BFF, en todos los entornos).
  2. **Fallback dev opt-in** (solo local/dev): header `X-Tenant-Slug` (o `X-Tenant-Id`, decisi��n de implementaci��n) habilitado ��nicamente con `app.tenancy.dev-header-enabled=true` (default `false`). El valor DEBE mapear a un tenant activo; si falta/no mapea => 4xx fail-closed. Nunca habilitado por defecto en prod.
  3. Contexto autenticado: claim `tenant_id` del JWT (fuente de verdad para identidad).
- Alternativa local recomendada: usar subdominios `*.localhost` y mantener solo resoluci��n por Host.
- Regla fail-closed: endpoint tenant-scoped sin tenant resoluble => `400/401` seg��n caso (nunca fallback silencioso a "default" excepto migraci��n controlada documentada).
- Regla de coherencia: si hay tenant por host y tenant por token, deben coincidir; mismatch => `403` (o `401` en flujo auth, seg��n endpoint) y no se ejecuta la acci��n.
- `TenantContext` (holder request-scoped, limpiado en finally) expone `tenantId` a la capa de aplicaci��n/infra. `shared` solo aporta el tipo/utilidad neutra; la resoluci��n concreta vive en `identity`/config web.

### D3. Seguridad / identidad tenant-aware
- `CurrentUser` pasa a incluir `tenantId`.
- JWT interno incluye claim `tenant_id` (y `sub` sigue siendo user id). `JwtService` y `JwtDecoder` lo validan.
- `identity.users`: elimina unicidad global de email; a��ade `tenant_id` y `UNIQUE (tenant_id, email)`. B��squedas por email se hacen por `(tenant_id, email)`.
- Identidad externa: v��nculo por `(tenant_id, external_issuer, external_subject)`; sync crea/actualiza usuario dentro del tenant resuelto.
- `web_sessions`: a��ade `tenant_id`; autenticaci��n por cookie valida sesi��n + pertenencia al tenant.
- Bootstrap admin: por tenant (configurado para tenant default en dev; sin crear admins cross-tenant).
- M2M/OIDC: **primario** = claim `tenant_id` (UUID) en el token (self-contained/auditable). **Fallback de compatibilidad (temporal, opt-in)** = mapping expl��cito `issuer + client_id -> tenant_id` en configuraci��n de confianza (no en c��digo), solo para IdPs que no puedan emitir el claim; se valida en arranque/loguea y nunca otorga acceso cross-tenant. Si no hay claim ni mapping: se rechaza (fail-closed). `SYSTEM_USER_ID` solo se usa con tenant expl��cito.
- Webhook de pagos (slice futuro): resolver tenant por lookup interno del `payment_intent` + secreto/config por tenant; nunca confiar en payload no confiable para elegir tenant.

### D4. Contratos y eventos (preparaci��n para slices siguientes)
- Contratos API internos que identifiquen recursos de negocio deber��n incorporar `tenantId` en slices siguientes (catalog/orders/payments/notifications/cart).
- Eventos de dominio futuros incluir��n `tenantId`; en este slice se define la regla y se ajustan los eventos existentes solo si su emisor cambia.
- No se a��ade `tenant_id` a m��dulos de negocio en este slice (fuera de alcance), salvo lo estrictamente necesario para compilar la base de identity/security.

### D5. DB / Flyway
- Migraci��n nueva (no editar V1-V11): crea `tenants`, inserta tenant `default` estable, a��ade `tenant_id` a `users` y `web_sessions`, backfill, constraints NOT NULL/FK/unique/��ndices.
- Mantener convenci��n schema-per-module y m��dulo Flyway owner (`identity`/`__root__` seg��n decisi��n de ubicaci��n de `tenants`).

## Alternatives considered
- **Schema por tenant**: descartado. Los schemas ya representan m��dulos (ADR-0016); mezclar dimensiones rompe la estructura y complica Flyway/Modulith.
- **DB por tenant**: descartado para 2 tiendas iniciales por coste operativo y complejidad de datasource/Flyway/outbox; se reconsidera ante requisitos regulatorios fuertes.
- **Solo claim JWT sin resoluci��n por host**: insuficiente para endpoints p��blicos (cat��logo) y para separar storefronts por dominio; adem��s no evita uso accidental de token en host equivocado.
- **Tenant por path (`/t/{slug}`)**: simple para demo, peor para SEO/UX de dos ecommerces reales; se deja como posible fallback dev.
- **Header de tenant como mecanismo principal**: rechazado en prod por riesgo de falsificaci��n/errores de integraci��n; se acepta solo como fallback dev opt-in (`app.tenancy.dev-header-enabled=false` por defecto) o uso de `*.localhost`.
- **Mapping `client_id -> tenant` como modelo principal M2M**: rechazado; acopla operaci��n y puede crear clientes cross-tenant mal configurados. Se permite solo como compatibilidad temporal expl��cita; primario = claim `tenant_id`.
- **RLS PostgreSQL en este slice**: descartado por ahora (complejidad con pool/rol/SET LOCAL y pruebas); se usar�� enforcement expl��cito en app + tests + posibilidad de RLS posterior.
- **Un ��nico usuario global con membres��as**: m��s flexible, pero contradice el requisito actual "usuarios... todo distinto" y aumenta complejidad inicial.

## Trade-offs
- (+) Compatible con Spring Modulith, Flyway, JPA y schema-per-module existente.
- (+) Aislamiento claro con bajo coste operativo para 2+ tiendas.
- (+) Base extensible a slices de datos por m��dulo.
- (-) Requiere disciplina: toda query nueva debe filtrar por `tenant_id`.
- (-) Cambia contratos de auth/seguridad (claim nuevo, unicidad email).
- (-) Backfill/migraci��n de datos existentes necesita cuidado en entornos reales.

## Failure mode
- Si el resolver no encuentra tenant o hay mismatch host/token: la request falla (fail-closed) con ProblemDetail; no se ejecuta l��gica de negocio.
- Si una sesi��n/token viejo no trae `tenant_id`: se rechaza como no autenticado/inv��lido seg��n flujo, forzando re-login.
- Si una migraci��n deja `tenant_id` nulo o constraints inconsistentes: falla en arranque/validaci��n (Flyway/DDL), no en runtime silencioso.

## Observability / operational impact
- A��adir `tenantId` al contexto de logging/MDC (cuando exista) y m��tricas de seguridad (auth failure / access denied) con baja cardinalidad controlada.
- Logs de resoluci��n de tenant en nivel WARN/INFO solo ante mismatch/configuraci��n inv��lida (sin PII).
- Auditor��a de arranque: validar tenants configurados/hosts duplicados.

## Rollout / migration
1. Desplegar migraci��n que crea tenant `default` y backfillea identity/sessions.
2. Desplegar c��digo que emite/valida `tenant_id` en JWT y resuelve tenant.
3. Invalidar sesiones antiguas (o aceptar ventana de re-login) documentada.
4. Activar enforcement fail-closed por host/claim.
5. Continuar con slices por m��dulo de negocio.

## ADR
- `docs/adr/0018-multi-tenant-row-level-foundation.md`

## Status
proposed
