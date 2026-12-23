# identity Specification

## Purpose

TBD - created by archiving change 001-mvp-ecommerce. Update Purpose after archive.

## Requirements

### Requirement: Registro

`POST /api/auth/register` DEBE crear un usuario con email único (case-insensitive), contraseña
hasheada con BCrypt (nunca en claro) y rol `USER`. El cliente NO DEBE poder elegir su rol. La
contraseña DEBE tener 8-72 caracteres, al menos una letra y un número. DEBE devolver un JWT y el
perfil público, sin `passwordHash`.

#### Scenario: Registro válido

- **WHEN** se envían email nuevo, contraseña válida y nombre
- **THEN** recibe 201 con `accessToken` y `user.role = USER`
- **AND** en la base de datos solo hay un hash BCrypt

#### Scenario: Email duplicado

- **WHEN** se repite el email con otra capitalización
- **THEN** recibe 409

#### Scenario: Contraseña débil

- **WHEN** la contraseña no cumple la política
- **THEN** recibe 400 con el detalle del campo

### Requirement: Login con JWT

`POST /api/auth/login` DEBE verificar la contraseña y emitir un JWT HS256 con los claims
`sub` (UUID del usuario), `email`, `name`, `role`, `iss`, `iat` y `exp`. Credenciales inválidas
DEBEN devolver 400 con un mensaje genérico (sin revelar si el email existe).

#### Scenario: Login correcto

- **WHEN** email y contraseña son correctos
- **THEN** recibe 200 con el token y su expiración

#### Scenario: Usuario inexistente o contraseña errónea

- **WHEN** alguno no coincide
- **THEN** recibe 400 con "Invalid email or password."

### Requirement: Rutas protegidas

Las rutas privadas (`/api/cart/**`, `/api/orders/**`, `/api/notifications/**`, simulación de pago)
DEBEN exigir `Authorization: Bearer <jwt>`. Sin token o con token inválido/caducado DEBEN devolver
401. El catálogo, las categorías, el registro, el login y el health DEBEN ser públicos.

#### Scenario: Sin token

- **WHEN** se llama a `GET /api/orders` sin cabecera
- **THEN** recibe 401

#### Scenario: Token manipulado
- **WHEN** se altera la firma del JWT
- **THEN** recibe 401

### Requirement: Roles

Los endpoints administrativos DEBEN usar `@PreAuthorize("hasRole('ADMIN')")`. El claim `role` se
traduce a la autoridad `ROLE_<valor>` en el converter del resource server.

#### Scenario: USER en endpoint ADMIN

- **WHEN** un `USER` intenta crear un producto
- **THEN** recibe 403

### Requirement: CORS explícito

La configuración DEBE permitir solo orígenes configurados por entorno
(`app.cors.allowed-origins`), con credenciales y cabeceras explícitas. `*` con credenciales DEBE
provocar un fallo de arranque.

#### Scenario: Origen no permitido

- **WHEN** un navegador de `http://evil.example` llama a la API
- **THEN** no recibe `Access-Control-Allow-Origin`

### Requirement: Rate limiting en endpoints sensibles

Los endpoints `/api/auth/**` y `/api/payments/**` DEBEN limitarse por IP y ventana deslizante. Al
superar el límite DEBE responder 429 como `ProblemDetail`.

#### Scenario: Fuerza bruta

- **WHEN** se superan las peticiones configuradas en un minuto
- **THEN** recibe 429

### Requirement: Cuentas demo solo en local

El seeder DEBE activarse únicamente con `app.seed-demo-data=true` (perfil `local`). En producción
DEBE estar desactivado.

#### Scenario: Producción

- **WHEN** arranca con el perfil por defecto
- **THEN** no se crean usuarios demo
