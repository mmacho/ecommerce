# Logto (IdP) - POC setup

ShopStack usa Logto como IdP externo para:
- **M2M** (`client_credentials`) con API Resource `https://api.shopstack.local`.
- **Login de usuarios** (email/password + Google) mediante SPA OIDC.

## Valores (este POC)
- Issuer: `https://w5y11l.logto.app/oidc`
- API Resource / audience: `https://api.shopstack.local`
- SPA App ID (frontend): `gikyc2gufllss6d6sqal3`
- Redirect URIs SPA: `http://localhost:4200/callback`, `https://ecommerce-nine-rho-59.vercel.app/callback`
- Post logout: `http://localhost:4200`, `https://ecommerce-nine-rho-59.vercel.app`

## Backend
- Config: `app.security.m2m.enabled`, `app.security.m2m.issuer`, `app.security.m2m.audience` (env: `M2M_ENABLED`, `M2M_ISSUER`, `M2M_AUDIENCE`).
- El backend valida JWTs de Logto (JWKS del issuer) y acepta `typ=at+jwt`.
- Usuarios Logto (subject no UUID): se provisionan/enlazan a usuario interno por `external_issuer + external_subject` y se usa el UUID interno para ownership/auditoría.
- Roles: se leen de claim `roles` (array). Fallback POC: `USER` (y admin por configuración/rol asignado).

## Frontend
- Config en `apps/frontend/src/environments/environment*.ts` (`logto.endpoint/appId/resource`).
- Flujo: redirect a Logto (`/callback`), token de acceso para API resource, logout en Logto.

## M2M (recordatorio)
- El secret M2M vive solo en Logto/cliente externo.
- Scopes: `shopstack.read`, `shopstack.write` (asignados por rol M2M en Logto).
