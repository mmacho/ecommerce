> Estado: **planned / partial (diseño inicial)**; no hay implementación M2M `client_credentials` en backend.

﻿# Cambio 006 - Autenticación con Logto IdP (M2M + usuarios)

> Nota: el alcance evolucionó desde "M2M client_credentials" a autenticación unificada con Logto (M2M + login de usuarios Google/email) para POC.

## Intención
Unificar autenticación en Logto (IdP externo) para:
- M2M (`client_credentials`) para integraciones/agentes.
- Login de usuarios (email/password + Google/social) sin mantener auth local en POC.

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

## Solape con 009 (security-hardening)
- 006 cubre la parte de 009 Fase 2 "frontend en memoria, no localStorage": login delegado a Logto (Google/email), frontend sin `localStorage` de tokens y backend valida JWT del IdP.
- 006 **no** cubre el resto de 009: headers de seguridad Vercel, `max-page-size`, rate-limit por ruta sensible, auditoría BOLA/BFLA, BFF same-origin/cookie/CSRF con Logto (requiere ADR), métricas/logs de seguridad ni tests de concurrencia/idempotencia.
- E2E Playwright sigue pendiente de adaptación al flujo Logto (decisión de credenciales/entorno de test CI).
