# Especificación - Autenticación con Logto (M2M + usuarios)

## ADDED Requirements

### Requirement: Autenticación M2M con client credentials (Logto)
El sistema SHALL aceptar tokens de acceso OAuth2 `client_credentials` emitidos por Logto cuando M2M está habilitado.

#### Scenario: Token M2M válido es aceptado
- **GIVEN** `app.security.m2m.enabled=true` y `issuer`/`audience` configurados
- **AND** un cliente obtiene un access token por `client_credentials` con scope `shopstack.read`
- **WHEN** llama a un endpoint permitido para M2M con `Authorization: Bearer <token>`
- **THEN** la petición se autentica
- **AND** se validan `iss`, firma/JWKS, expiración y `aud` (token `at+jwt` aceptado).

#### Scenario: Token M2M inválido o no confiable es rechazado
- **WHEN** token ausente, expirado, malformado, issuer/audience incorrectos o firma inválida
- **THEN** la API responde `401` ProblemDetail.

### Requirement: Login de usuarios delegado a Logto (OIDC)
El sistema SHALL confiar en tokens de acceso de usuario emitidos por Logto (SPA/Google/email) para autenticar usuarios en la API.

#### Scenario: Usuario autenticado en Logto accede a la API
- **GIVEN** un usuario inicia sesión en Logto (email/password o Google)
- **WHEN** llama a un endpoint autenticado con su access token de Logto
- **THEN** la API valida el token (issuer/JWKS/audience)
- **AND** resuelve/crea un usuario interno de negocio por `issuer + subject`
- **AND** aplica rol (`ADMIN`/`USER`) desde claims/config.

#### Scenario: Usuario sin rol explícito
- **WHEN** el token válido no trae rol mapeable
- **THEN** el backend aplica fallback seguro `USER` (POC).

### Requirement: Resolución de identidad interna
El sistema SHALL mantener un usuario interno (UUID) para ownership/auditoría y enlazarlo a identidad externa Logto.

#### Scenario: Primer login externo
- **WHEN** llega un token válido de usuario Logto no visto antes
- **THEN** se crea/enlaza usuario interno con `external_issuer` + `external_subject`
- **AND** se conserva UUID interno para pedidos/carrito/notificaciones.

### Requirement: Autorización por scopes/roles
- M2M: scopes (`SCOPE_shopstack.read|write`) para endpoints explícitamente permitidos (ej. MCP).
- Usuarios: roles (`ROLE_USER`/`ROLE_ADMIN`) como hoy.
- Endpoints user-owned siguen requiriendo principal de usuario; M2M no sustituye ownership de usuario.

### Requirement: Valores seguros por defecto
- M2M/confianza externa deshabilitada por defecto.
- Sin secretos en repo (`M2M_ISSUER`, `M2M_AUDIENCE`, secretos solo en Logto/env).

### Requirement: MCP sigue sin ser público
- `/mcp` requiere autenticación; M2M solo con scope explícito autorizado.
