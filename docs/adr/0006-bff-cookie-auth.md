# ADR 0006 - BFF con sesión cookie HttpOnly para auth web

- Estado: aceptada
- Fecha: 2026-12-30

## Contexto

El frontend (Angular SPA en Vercel) usaba Logto con `@logto/browser` y enviaba `Authorization: Bearer <access_token>` a la API (Render). Los tokens eran accesibles a JS (almacenamiento del SDK), lo que aumenta impacto de XSS (exfiltración/uso del token). Aunque es aceptable para POC, se busca best practice.

La API y el frontend ya son same-origin para `/api/*` mediante rewrite de Vercel (#27), lo que simplifica cookies same-site.

## Decisión

Adoptar patrón **BFF (Backend-for-Frontend) en el backend Spring Boot** con sesión server-side y cookie HttpOnly:

- Login: SPA redirige a `GET /api/auth/login` (backend). Backend redirige a Logto (OIDC Authorization Code + PKCE, cliente confidencial).
- Callback: `GET /api/auth/callback` en backend intercambia code por tokens, sincroniza identidad local, crea sesión server-side y establece cookie `HttpOnly; Secure; SameSite=Lax; Path=/`.
- API browser: la SPA llama `/api/*` same-origin con `credentials: include`; backend autentica por cookie de sesión.
- CSRF: doble-submit token (`XSRF-TOKEN` cookie no HttpOnly + header `X-XSRF-TOKEN`) para métodos mutadores en rutas autenticadas por cookie.
- Logout: `POST /api/auth/logout` invalida sesión local y (opcional) redirige a end-session de Logto.
- M2M/MCP: mantiene JWT Bearer (`Authorization`) para clientes machine-to-machine; no usa cookie.

Tokens de Logto quedan server-side (no expuestos a JS).

## Alternativas consideradas

1. **Mantener SPA + Bearer en JS**: simple, pero token accesible a JS.
2. **BFF en Vercel Functions/Node**: añade runtime/infra adicional; más piezas.
3. **Token en memoria solo**: reduce persistencia, pero sigue accesible a JS y complica refresh/multi-tab.

## Consecuencias

Positivas:
- Reduce riesgo de exfiltración de tokens por XSS.
- Alineado con BCP OAuth 2.0 for Browser-Based Applications.
- Same-origin proxy ya existente simplifica cookies/CSRF.

Negativas:
- Más complejidad (sesiones, CSRF, refresh, logout, estado).
- Requiere migración de frontend y tests.
- Sesión server-side requiere almacenamiento y limpieza.

## Notas de implementación

- Cookie sesión: `__Host-shopstack_session` (o nombre equivalente), `HttpOnly`, `Secure`, `SameSite=Lax`, `Path=/`.
- CSRF: no aplicar a endpoints M2M/JWT; aplicar a cookie-auth en mutaciones.
- Mantener compatibilidad JWT Bearer para M2M/MCP.
- No loggear tokens/cookies/secretos.
