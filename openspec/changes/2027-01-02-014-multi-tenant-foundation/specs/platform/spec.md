# platform Specification (delta)

## ADDED Requirements

### Requirement: Registro de tenants
El sistema DEBE mantener un registro de tenants (tiendas/empresas) con identidad estable (`tenant_id` UUID), `slug` ��nico, nombre y estado. El sistema DEBE disponer de un tenant por defecto para backfill/migraci��n de entornos existentes.

#### Scenario: Tenant por defecto disponible tras migraci��n
- **WHEN** se aplica la migraci��n de fundaci��n multi-tenant en una base existente
- **THEN** existe un tenant por defecto con `tenant_id` estable
- **AND** los datos de identity existentes quedan asociados a ese tenant

#### Scenario: Slug de tenant duplicado
- **WHEN** se intenta crear o persistir un tenant con un `slug` ya existente
- **THEN** la operaci��n falla con conflicto de unicidad
- **AND** no se crea un segundo tenant con el mismo `slug`

### Requirement: Resoluci��n de tenant fail-closed
El sistema DEBE resolver el `tenant_id` de cada request tenant-scoped antes de ejecutar l��gica de negocio. La resoluci��n DEBE usar `Host`/`X-Forwarded-Host` como mecanismo principal. La resoluci��n DEBE ser fail-closed: si no hay tenant resoluble o el tenant est�� inactivo, la request no DEBE ejecutarse en un contexto ambiguo.

#### Scenario: Request p��blica resuelta por host
- **WHEN** llega una request tenant-scoped con un `Host` asociado a un tenant activo
- **THEN** el sistema establece el `TenantContext` con ese `tenant_id`
- **AND** la l��gica de negocio se ejecuta solo dentro de ese tenant

#### Scenario: Host desconocido
- **WHEN** llega una request tenant-scoped con un `Host` que no corresponde a ning��n tenant activo
- **THEN** el sistema rechaza la request con error de cliente (4xx)
- **AND** no se ejecuta l��gica de negocio ni se usa un tenant por defecto impl��cito

#### Scenario: Endpoint tenant-scoped sin tenant resoluble
- **WHEN** llega una request a un endpoint tenant-scoped sin tenant resoluble por host ni por contexto autenticado v��lido
- **THEN** el sistema rechaza la request (fail-closed)
- **AND** la respuesta no expone datos de ning��n tenant

#### Scenario: Fallback dev por header habilitado
- **WHEN** `app.tenancy.dev-header-enabled=true` y llega una request sin host mapeable pero con header de tenant (`X-Tenant-Slug` o `X-Tenant-Id`) que mapea a un tenant activo
- **THEN** el sistema establece el `TenantContext` con ese tenant
- **AND** la resoluci��n queda auditada como fallback dev

#### Scenario: Fallback dev por header deshabilitado
- **WHEN** `app.tenancy.dev-header-enabled=false` y llega una request sin host mapeable pero con header de tenant
- **THEN** el sistema ignora el header para resoluci��n
- **AND** rechaza la request por falta de tenant resoluble (fail-closed)

### Requirement: Coherencia de tenant entre host y token
Cuando una request autenticada incluye tenant resuelto por host y tenant en el token, el sistema DEBE validar que ambos coinciden.

#### Scenario: Tenant de token coincide con tenant de host
- **WHEN** un usuario autenticado env��a una request a un host cuyo tenant coincide con el `tenant_id` del token
- **THEN** el sistema acepta el contexto de tenant
- **AND** procesa la request normalmente

#### Scenario: Tenant de token no coincide con tenant de host
- **WHEN** un usuario autenticado env��a una request a un host cuyo tenant no coincide con el `tenant_id` del token
- **THEN** el sistema rechaza la request con 401 o 403 seg��n el flujo de autenticaci��n
- **AND** no ejecuta la mutaci��n ni devuelve datos del tenant del host

### Requirement: Contexto de tenant en autenticaci��n m��quina (M2M)
El sistema DEBE exigir contexto de tenant expl��cito para tokens M2M/OIDC usados en endpoints tenant-scoped.

#### Scenario: Token M2M con tenant v��lido
- **WHEN** un cliente M2M autenticado presenta un token con `tenant_id` v��lido y permitido
- **THEN** el sistema establece el contexto de seguridad con ese `tenant_id`
- **AND** autoriza la request seg��n los scopes/roles del token

#### Scenario: Token M2M sin tenant resoluble
- **WHEN** un cliente M2M autenticado presenta un token sin `tenant_id` resoluble para un endpoint tenant-scoped
- **THEN** el sistema rechaza la request con 401 o 403
- **AND** no ejecuta la acci��n en un tenant por defecto impl��cito
