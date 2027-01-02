# ADR 0018 - Fundaci��n multi-tenant row-level (tenant + identity + contexto de seguridad)

- Estado: Aceptado
- Fecha: 2027-01-02
- Relacionado: `openspec/changes/2027-01-02-014-multi-tenant-foundation/`, m��dulos `shared`/`identity` (y `tenant` si se extrae), ADR-0016

## Contexto
ShopStack necesita soportar dos ecommerces distintos con usuarios, cat��logos y operaci��n aislados. El estado actual es single-tenant: no existe `tenant_id`, el email de usuario es ��nico global, `CurrentUser` no lleva tenant, y las tablas de negocio no tienen discriminador de tenant. La arquitectura ya es un monolito modular con Spring Modulith, schema-per-module (ADR-0016), Flyway y sin FKs cross-module (V11).

Se requiere una base que permita aislamiento real sin romper las reglas del repo (spec-first, Flyway, m��dulos, DTOs, seguridad fail-closed) y que pueda extenderse por slices al resto de m��dulos.

## Decisi��n
- Adoptar **multi-tenancy row-level** en PostgreSQL compartido: una misma DB/esquemas por m��dulo, con columna `tenant_id UUID NOT NULL` en tablas de negocio tenant-scoped.
- Crear un registro de `tenants` (tenant por defecto para backfill/migraci��n).
- Resolver tenant de forma **fail-closed**:
  - requests p��blicas/tenant-scoped por `Host` (dominio/subdominio de la tienda);
  - requests autenticadas por claim `tenant_id` en JWT (fuente de verdad);
  - si host y token est��n presentes, deben coincidir.
- Extender seguridad/identidad:
  - `CurrentUser` incluye `tenantId`;
  - JWT interno incluye `tenant_id`;
  - usuarios ��nicos por `(tenant_id, email)`;
  - identidad externa y sesiones web vinculadas por tenant;
  - bootstrap admin por tenant;
  - M2M/OIDC exige contexto de tenant expl��cito para endpoints tenant-scoped.
- Enforcement principal en aplicaci��n: `TenantContext` + filtros de repositorio/use cases por `tenant_id` + tests de aislamiento (cross-tenant => 404/no leak). RLS queda como hardening futuro opcional.

## Alternativas consideradas
- **DB por tenant**: mayor aislamiento f��sico, pero alto coste operativo (migraciones/conexiones/backups/observabilidad por tenant) y complejidad con un solo datasource/Flyway/outbox. Rechazada para 2 tiendas iniciales.
- **Schema por tenant**: colisiona con schema-per-module ya adoptado (ADR-0016) y complica routing/Flyway/Modulith. Rechazada.
- **Tenant solo por claim JWT**: no cubre cat��logo p��blico ni previene mismatch host/token. Rechazada como ��nica estrategia.
- **Tenant por path (`/t/{slug}`)**: ��til para demo, peor para dos ecommerces reales (SEO/UX/dominios). No elegida como principal.
- **RLS PostgreSQL inmediata**: defensa fuerte, pero a��ade complejidad de roles/pool/`SET LOCAL` y pruebas. Pospuesta; se mantiene como refuerzo.
- **Cuenta global con membres��as multi-tenant**: flexible, pero no cumple el requisito inicial de usuarios completamente distintos y aumenta complejidad.

## Consecuencias
- (+) Compatible con la arquitectura actual (Spring Modulith, Flyway, JPA, schema-per-module).
- (+) Permite dos tiendas aisladas en el mismo despliegue con coste operativo bajo.
- (+) Base clara para extender `tenant_id` a cat��logo/carrito/pedidos/pagos/notificaciones.
- (-) Exige disciplina en todas las queries/comandos/eventos para incluir `tenant_id`.
- (-) Requiere migraci��n cuidadosa de datos/unicidades y compatibilidad de tokens/sesiones.
- (-) La integridad cross-tenant depende principalmente de la capa de aplicaci��n (mitigada con tests/hardening).

## Qu�� debe saber defender el estudiante
- Por qu�� row-level tenant es el mejor trade-off para 2 tiendas en este monolito modular.
- Por qu�� schema-per-module no debe mezclarse con schema-per-tenant.
- Diferencia entre resoluci��n de tenant (host) y fuente de verdad autenticada (claim JWT).
- Por qu�� fail-closed y por qu�� cross-tenant debe responder 404/no leak en recursos de usuario.
- Qu�� cambia en unicidad (email/slug/idempotency) al pasar de global a por-tenant.
- C��mo extender la base a otros m��dulos sin romper Modulith/Flyway/contratos.
