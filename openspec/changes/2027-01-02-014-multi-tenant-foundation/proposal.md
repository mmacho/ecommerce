# 014 ? Multi-tenant foundation (slice 1-2)

## Why
ShopStack es hoy single-tenant: usuarios, cat��logo, carrito, pedidos, pagos y notificaciones viven en un ��nico espacio global (email/slug/idempotency ��nicos globales, `CurrentUser` sin tenant). Se necesita dar soporte a **dos ecommerces distintos** (y dejar base para m��s) con usuarios, cat��logos y operaci��n aislados. Sin una base de tenancy, cualquier intento de separar datos por tienda ser�� ad-hoc y propenso a fugas cross-tenant.

Este change establece la **fundaci��n multi-tenant** (slice 1-2): modelo de tenant + contexto/seguridad + identidad tenant-aware. No implementa todav��a el aislamiento de datos de negocio del resto de m��dulos (cat��logo/carrito/pedidos/pagos/notificaciones), que se har�� en slices posteriores siguiendo esta base.

## What Changes
- A��ade el concepto de dominio `Tenant` (registro de tienda/empresa) y `tenant_id` como discriminador de aislamiento (row-level) en la base de datos.
- A��ade resoluci��n de tenant fail-closed (host/subdominio para contexto p��blico y claim JWT como fuente de verdad autenticada) y `TenantContext`/propagaci��n en backend.
- Extiende el contexto de seguridad (`CurrentUser`, JWT claims, BFF session, M2M) para incluir `tenantId`.
- Hace la identidad tenant-aware: unicidad de usuarios por tenant (`tenant_id + email`), vinculaci��n de identidad externa por tenant, sesiones web por tenant y bootstrap admin por tenant.
- Define contratos/reglas para que los slices siguientes a��adan `tenant_id` a cat��logo/carrito/pedidos/pagos/notificaciones sin rehacer la base.
- Incluye ADR de la decisi��n de multi-tenancy row-level.

## Capabilities
- `platform`: fundamento de tenant (modelo, resoluci��n, contexto, guardas fail-closed).
- `identity`: identidad y autenticaci��n scoped por tenant.

## Impact
- M��dulos backend: `shared` (contexto/utilidades de tenant), `identity` (dominio/auth/BFF/M2M/bootstrap), nuevo `tenant` o equivalente m��nimo de plataforma (seg��n dise��o), configuraci��n de seguridad.
- DB (Flyway, migraciones nuevas): tablas/columnas/constraints/��ndices para tenant y scoping de identity/sesiones; backfill de datos existentes a un tenant por defecto.
- Contrato/API: respuestas/claims de auth incluyen tenant; errores claros ante tenant ausente o mismatch.
- Seguridad: prevenci��n de autenticaci��n/uso cross-tenant; M2M debe llevar contexto de tenant.
- Frontend/E2E: impacto m��nimo en este slice (solo compatibilidad de auth/claims si aplica); el aislamiento de UI por host se completa en slices posteriores.

## Out of scope
- A��adir `tenant_id` y aislamiento de queries/handlers a `catalog`, `cart`, `orders`, `payments`, `notifications` (slices posteriores).
- UI de administraci��n de tenants / self-service onboarding.
- Temas/branding por tenant, cat��logos o precios distintos por configuraci��n avanzada.
- Aislamiento f��sico por DB/schema por tenant o despliegue separado por tenant.
- Row Level Security (RLS) de PostgreSQL (hardening opcional posterior; este slice usa enforcement en app).
- Migraci��n autom��tica de usuarios existentes entre tenants.

## Risks
- Fuga cross-tenant si alguna ruta no resuelve/aplica tenant (mitigaci��n: fail-closed, repos/queries por `tenant_id`, tests de aislamiento).
- Cambio de unicidad de email (global -> por tenant) requiere migraci��n y ajuste de login/lookup.
- Tokens/sesiones existentes sin `tenant_id` quedan incompatibles (mitigaci��n: estrategia de rollout/backfill definida en dise��o).
- M2M/webhook pueden quedar ambiguos sin tenant (mitigaci��n: exigir tenant en claims/configuraci��n).

## Status
proposed
