# identity Specification (delta)

## MODIFIED Requirements

### Requirement: Registro
`POST /api/auth/register` DEBE crear un usuario dentro del tenant resuelto con email ��nico por tenant (case-insensitive), contrase��a hasheada con BCrypt (nunca en claro) y rol `USER`. El cliente NO DEBE poder elegir su rol. La contrase��a DEBE tener 8-72 caracteres, al menos una letra y un n��mero. DEBE devolver un JWT y el perfil p��blico, sin `passwordHash`. El JWT DEBE incluir el `tenant_id` del tenant resuelto.

#### Scenario: Registro v��lido
- **WHEN** se env��an email nuevo, contrase��a v��lida y nombre en un tenant resuelto
- **THEN** recibe 201 con `accessToken` y `user.role = USER`
- **AND** el token incluye `tenant_id` del tenant resuelto
- **AND** en la base de datos solo hay un hash BCrypt

#### Scenario: Email duplicado en el mismo tenant
- **WHEN** se repite el email con otra capitalizaci��n dentro del mismo tenant
- **THEN** recibe 409
- **AND** no se crea una segunda cuenta

#### Scenario: Mismo email en tenants distintos
- **WHEN** se registra un email que ya existe en otro tenant distinto
- **THEN** el registro se crea correctamente en el tenant resuelto
- **AND** las cuentas quedan aisladas (IDs y credenciales independientes por tenant)

#### Scenario: Contrase��a d��bil
- **WHEN** la contrase��a no cumple la pol��tica
- **THEN** recibe 400 con el detalle del campo

### Requirement: Login con JWT
`POST /api/auth/login` DEBE verificar la contrase��a dentro del tenant resuelto y emitir un JWT HS256 con los claims `sub` (UUID del usuario), `tenant_id`, `email`, `name`, `role`, `iss`, `iat` y `exp`. Credenciales inv��lidas DEBEN devolver 400 con un mensaje gen��rico (sin revelar si el email existe ni si pertenece a otro tenant).

#### Scenario: Login correcto
- **WHEN** email y contrase��a son correctos para el tenant resuelto
- **THEN** recibe 200 con el token y su expiraci��n
- **AND** el token incluye `tenant_id` y `sub` del usuario de ese tenant

#### Scenario: Usuario inexistente o contrase��a err��nea
- **WHEN** alguno no coincide dentro del tenant resuelto
- **THEN** recibe 400 con "Invalid email or password."

#### Scenario: Credenciales v��lidas en otro tenant
- **WHEN** un usuario usa credenciales v��lidas de un tenant distinto al tenant resuelto por la request
- **THEN** recibe 400 con "Invalid email or password."
- **AND** no se emite token para el tenant incorrecto

### Requirement: Rutas protegidas
Las rutas privadas (`/api/cart/**`, `/api/orders/**`, `/api/notifications/**`, simulaci��n de pago) DEBEN exigir `Authorization: Bearer <jwt>` con `tenant_id` v��lido. Sin token o con token inv��lido/caducado DEBEN devolver 401. Un token v��lido pero con `tenant_id` que no coincide con el tenant resuelto de la request DEBE ser rechazado (401 o 403 seg��n flujo) sin ejecutar la acci��n. El cat��logo, las categor��as, el registro, el login y el health DEBEN ser p��blicos, pero los endpoints p��blicos tenant-scoped DEBEN resolver tenant por host de forma fail-closed.

#### Scenario: Sin token
- **WHEN** se llama a `GET /api/orders` sin cabecera
- **THEN** recibe 401

#### Scenario: Token manipulado
- **WHEN** se altera la firma del JWT
- **THEN** recibe 401

#### Scenario: Token sin tenant_id
- **WHEN** se presenta un JWT v��lido en firma pero sin `tenant_id` resoluble
- **THEN** recibe 401
- **AND** no se establece contexto autenticado

### Requirement: Roles
Los endpoints administrativos DEBEN usar `@PreAuthorize("hasRole('ADMIN')")`. El claim `role` se traduce a la autoridad `ROLE_<valor>` en el converter del resource server. Los roles son scoped por tenant: un ADMIN de un tenant no tiene autoridad administrativa en otro tenant.

#### Scenario: USER en endpoint ADMIN
- **WHEN** un `USER` intenta crear un producto
- **THEN** recibe 403

#### Scenario: ADMIN de otro tenant
- **WHEN** un usuario con rol ADMIN en el tenant A presenta un token de tenant A contra el contexto del tenant B
- **THEN** recibe 401 o 403
- **AND** no se ejecuta la operaci��n administrativa en el tenant B

## ADDED Requirements

### Requirement: Sesiones web (BFF) scoped por tenant
Las sesiones web creadas por el flujo BFF DEBEN estar asociadas a un `tenant_id` y solo DEBEN autenticar requests dentro de ese tenant.

#### Scenario: Sesi��n BFF v��lida en su tenant
- **WHEN** una request presenta cookie de sesi��n v��lida asociada al tenant resuelto
- **THEN** el sistema autentica al usuario de ese tenant
- **AND** establece el contexto de seguridad con `tenant_id`

#### Scenario: Sesi��n BFF usada en otro tenant
- **WHEN** una request presenta cookie de sesi��n v��lida pero asociada a un tenant distinto al tenant resuelto
- **THEN** el sistema rechaza la autenticaci��n de esa sesi��n
- **AND** no establece contexto autenticado cross-tenant

### Requirement: Identidad externa vinculada por tenant
La vinculaci��n/sincronizaci��n de identidad externa (OIDC/BFF) DEBE resolverse por `(tenant_id, issuer, subject)` y DEBE crear o actualizar usuarios solo dentro del tenant resuelto.

#### Scenario: Primer login externo en un tenant
- **WHEN** un usuario externo autenticado por issuer+subject inicia sesi��n en un tenant donde no existe v��nculo previo
- **THEN** el sistema crea o vincula la cuenta local dentro de ese tenant
- **AND** no reutiliza ni modifica cuentas de otro tenant

#### Scenario: Mismo subject externo en tenants distintos
- **WHEN** el mismo par issuer+subject se autentica en dos tenants distintos
- **THEN** el sistema mantiene identidades locales separadas por tenant
- **AND** cada sesi��n/token queda asociada al tenant correspondiente

### Requirement: Bootstrap admin por tenant
El bootstrap de administrador DEBE ejecutarse en el contexto de un tenant expl��cito y no DEBE crear privilegios cross-tenant.

#### Scenario: Bootstrap admin en tenant por defecto
- **WHEN** arranca la aplicaci��n con bootstrap admin habilitado y tenant por defecto configurado
- **THEN** se crea o actualiza el admin solo en ese tenant
- **AND** no se crea el mismo admin en otros tenants

#### Scenario: Bootstrap admin deshabilitado
- **WHEN** arranca la aplicaci��n con bootstrap admin deshabilitado
- **THEN** no se crean ni modifican cuentas administrativas
