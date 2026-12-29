# Tareas - 006 Credenciales M2M client_credentials (Zitadel/Logto managed)

## 0 - EspecificaciÃ³n
- [x] Definir alcance: M2M vÃ­a issuer OIDC externo gestionado (`client_credentials`) conviviendo con el JWT de usuario actual de ShopStack.
- [x] Confirmar direcciÃ³n de proveedor: Zitadel Cloud o Logto Cloud (managed, requiere cuenta).
- [x] Revisar/aprobar proposal, design y spec.

## 1 - ConfiguraciÃ³n y plumbing de seguridad
- [x] AÃ±adir propiedades M2M (`app.security.m2m.enabled`, `issuer`, `audience`) con valores seguros por defecto (deshabilitado).
- [x] Implementar decodificaciÃ³n JWT multi-issuer cuando M2M estÃ© habilitado (ShopStack HS256 + OIDC/JWKS externo).
- [x] Validar tokens externos: `iss` confiable, `aud` esperado, firma/JWKS, expiraciÃ³n.
- [x] Mantener sin cambios el flujo actual de tokens de usuario.

## 2 - Mapeo de autorizaciÃ³n
- [x] Mapear tokens de usuario ShopStack (`role`) a authorities `ROLE_*` existentes (sin regresiÃ³n).
- [x] Mapear scopes de token M2M (`scope`/`scp`) a authorities `SCOPE_*`.
- [x] Definir/confirmar polÃ­tica de endpoints para scopes M2M (quÃ© endpoints permiten `shopstack.read` / `shopstack.write`).
- [x] Asegurar que `/mcp` siga autenticado; permitir solo scope M2M explÃ­citamente autorizado cuando estÃ© habilitado.

## 3 - AuditorÃ­a / manejo de identidad
- [x] Asegurar que el principal M2M no rompe `CurrentUser`/auditorÃ­a.
- [x] Usar fallback `SystemActors.SYSTEM_USER_ID` (o un actor de cliente dedicado) para atribuciÃ³n de auditorÃ­a M2M; documentar decisiÃ³n.

## 4 - Tests
- [x] Tests de seguridad/WebMvc: token de usuario vÃ¡lido sigue funcionando.
- [x] Tests de seguridad/WebMvc: token M2M vÃ¡lido + scope requerido => permitido.
- [x] Tests de seguridad/WebMvc: token ausente/invÃ¡lido/expirado/issuer incorrecto/audience incorrecto => 401.
- [x] Tests de seguridad/WebMvc: token M2M vÃ¡lido sin scope/rol requerido => 403.
- [x] RegresiÃ³n: login/registro y endpoints protegidos de usuario sin cambios.

## 5 - Docs y verificaciÃ³n
- [x] Documentar setup de Logto/Zitadel (API resource/audience, app M2M, scopes, peticiÃ³n de token). (`docs/engineering/logto-setup.md`)
- [x] Actualizar skill/config de seguridad con el modelo M2M y variables de entorno.
- [x] `pnpm verify` en verde.
- [ ] Archivar el change cuando estÃ© aceptado/implementado.

## 6 - Cobertura / solape con 009 (security-hardening)
- [x] Cubierto por 006 (equivalente a 009 Fase 2 "frontend en memoria, no localStorage"): login/registro delegados a Logto; frontend sin `localStorage` de tokens (SDK/memoria) y backend valida JWT IdP.
- [ ] Pendiente (fuera de 006, decidir estrategia): adaptar e2e Playwright al flujo Logto (credenciales/entorno de test CI) â€” actualmente e2e asume login local.
- [ ] No incluido en 006 (queda en 009): headers seguridad Vercel, `max-page-size`, rate-limit por ruta sensible, auditorÃ­a BOLA/BFLA + tests cross-user, BFF same-origin/cookie/CSRF con Logto (ADR), mÃ©tricas/logs de seguridad, tests de concurrencia/idempotencia.


