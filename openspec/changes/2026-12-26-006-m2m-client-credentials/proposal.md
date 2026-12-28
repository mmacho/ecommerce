> Estado: **planned / partial (diseño inicial)**; no hay implementación M2M `client_credentials` en backend.

﻿# Cambio 006 - Credenciales M2M `client_credentials` (Zitadel/Logto managed)

## Intención
Permitir que aplicaciones machine-to-machine (M2M) llamen a las APIs de ShopStack usando tokens OAuth2 `client_credentials` emitidos por un proveedor de identidad externo gestionado (Zitadel Cloud o Logto Cloud), sin romper el flujo actual de login de usuarios.

## Problema
- La autenticación actual solo soporta JWTs de usuario final emitidos por ShopStack (`/api/auth/login|register`, HS256, claim `role`).
- No existe flujo `client_credentials`, ni confianza en un issuer externo, ni autorización M2M basada en scopes.
- Las integraciones/agentes necesitan acceso API no interactivo.

## Alcance
- Confiar en un issuer OIDC externo gestionado para tokens M2M (Zitadel Cloud o Logto Cloud).
- Mantener sin cambios el flujo actual de JWT de usuario emitido por ShopStack.
- Validar tokens M2M por `iss` + JWKS + `aud`.
- Mapear scopes M2M a authorities (`SCOPE_*`) y aplicar reglas de autorización por endpoint.
- Documentar configuración/variables de entorno y pasos de alta.

## Fuera de alcance
- Sustituir login/registro de usuarios por un IdP externo.
- Autoalojar Zitadel/Logto.
- Tenancy por cliente más allá de scopes/roles.
- Cambios de UI.

## Diseño propuesto (alto nivel)
- El backend sigue siendo un **Resource Server** OAuth2 (stateless).
- Validación JWT multi-issuer:
  1. Issuer ShopStack (HS256, actual) para usuarios finales.
  2. Issuer OIDC externo (JWKS) para M2M.
- Mapeo de authorities:
  - Token de usuario (`role`) -> `ROLE_USER` / `ROLE_ADMIN` (actual).
  - Token M2M (`scope`/`scp`) -> `SCOPE_shopstack.read`, `SCOPE_shopstack.write` (configurable).
- La jerarquía de roles se mantiene: `ROLE_ADMIN > ROLE_USER`.
- `/mcp` sigue autenticado (sin acceso público).

## Seguridad
- Rechazar tokens con issuer/audience no confiables.
- Sin secretos en el repo; secretos/issuer/audience por variables de entorno.
- La allowlist mínima actual no cambia.
- 401 para token inválido/ausente, 403 para scope/rol insuficiente.

## Compatibilidad
- El login/registro de usuarios y los contratos API actuales siguen siendo compatibles.
- M2M deshabilitado por defecto (`app.security.m2m.enabled=false`).
