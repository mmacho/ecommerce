# Diseño - 006 Credenciales M2M client_credentials

## Contexto
ShopStack actualmente emite y valida sus propios JWT HS256 para usuarios finales. Spring Security está configurado como resource server stateless.

## Decisión
Soportar M2M mediante un issuer OIDC externo gestionado (Logto Cloud o Zitadel Cloud) usando `client_credentials`, manteniendo los JWT de usuario actuales.

## Configuración
```properties
app.security.jwt-secret=...
app.security.jwt-ttl=PT8H

app.security.m2m.enabled=false
app.security.m2m.issuer=https://<tenant>.logto.app/oidc
app.security.m2m.audience=https://api.shopstack.local
```

## Componentes
- `SecurityConfig`
  - Construir un `JwtDecoder` multi-issuer cuando M2M esté habilitado.
  - Decoder HS256 para tokens de usuario ShopStack.
  - Decoder OIDC/JWKS para issuer externo (`issuer`, validar `aud`).
- `JwtAuthenticationConverter` (compuesto)
  - Mapeo actual de rol para tokens ShopStack (`role` -> `ROLE_*`).
  - Mapeo de scopes para tokens M2M (`scope`/`scp` -> `SCOPE_*`).
- `CurrentUser` / auditoría
  - Tokens de usuario: UUID real del usuario.
  - Tokens M2M: fallback a `SystemActors.SYSTEM_USER_ID` (o un actor de cliente dedicado más adelante).
- Reglas de autorización
  - Mantener la política actual de endpoints.
  - Añadir checks de scope solo donde el acceso M2M esté previsto explícitamente.

## Formato de tokens
### Token de usuario (actual)
- Firmado por ShopStack HS256
- Claims: `sub` (UUID), `email`, `role`, `iss`

### Token M2M (externo)
- Emitido por Logto/Zitadel
- `grant_type=client_credentials`
- `iss` = issuer configurado
- `aud` incluye el audience de la API configurado
- `scope` contiene `shopstack.read` / `shopstack.write`

## Comportamiento de errores
- Token ausente/inválido/expirado/issuer incorrecto/audience incorrecto: 401
- Autenticado pero con scope/rol insuficiente: 403

## Estrategia de pruebas
- Tests de seguridad/WebMvc para 401/403/mapeo de scopes.
- Test de integración con JWKS/issuer mockeado o stub de decoder.
- Regresión: login/registro/flujo de usuario actual sin cambios.

## Despliegue/rollout
1. Añadir configuración (deshabilitada por defecto).
2. Añadir multi-decoder + converter.
3. Añadir tests.
4. Habilitar en entorno con secrets de issuer/audience.

## Alternativas consideradas
- Spring Authorization Server: control total pero más complejidad operativa/de código.
- Issuer externo gestionado (elegido): más rápido, OIDC estándar, menor mantenimiento.
