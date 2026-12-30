# Tareas - 009 Security hardening

> Estado: **parcial (fase 1 entregada en PR #16, backlog abierto)**. Base de seguridad existente (JWT stateless, CORS por env, rate limit configurable, secretos por env, ProblemDetail).

## Entregado (PR #16)
- [x] A?adir headers de seguridad en `vercel.json` (CSP/HSTS/XCTO/Referrer-Policy/Permissions-Policy/frame).
- [x] `SWAGGER_ENABLED` se mantiene en `true` por decisi?n POC (documentado; no best practice prod).
- [x] Cap de paginaci?n (`max-page-size`) y tests.
- [x] Rate limit por rutas sensibles + respuesta 429 ProblemDetail; tests (auth/pagos/orders POST).
- [x] Logs de seguridad (401/403/429, webhook inv?lido, fallos JWT/issuer/audience) sin PII/secrets.
- [x] Tests BOLA/BFLA/cross-user para casos cr?ticos entregados (order cancel cross-user, notification mark-read no-mutation) + ownership tests existentes.
- [x] Test de idempotencia webhook pagos.
- [x] `pnpm verify` verde en la fase entregada.

## Fase 0 - Baseline (pendiente)
- [ ] Fail-fast de secretos/config cr?ticos en entorno desplegado (JWT interno si aplica, webhook, OIDC/M2M cuando est? habilitado).

## Fase 1 - BOLA/BFLA (pendiente)
- [ ] Auditor?a endpoints con ID y cobertura de ownership completa.
- [ ] Ampliar tests automatizados cross-user (404/403, sin mutaci?n) al resto de recursos sensibles.

## Fase 2 - Sesi?n/transporte / BFF (dise?o previo) ? separado de auth local
> Auth local (login/registro propio) queda obsoleta por 006 (Logto). Esta fase cubre solo sesi?n/transporte.

- [x] Validar viabilidad Vercel Hobby/free (MCP): viable; project routes 0/100.
- [ ] ADR: BFF-lite por `vercel.json` rewrite `/api/(.*)` -> Render (sin Functions) + modelo de sesi?n/transporte.
- [ ] ADR espec?fico (si se elige cookie/BFF con Logto): integraci?n Logto + BFF + CSRF + cookies HttpOnly/SameSite/Secure + logout/revocaci?n (no asumir refresh token local de ShopStack).
- [ ] Cambiar frontend prod a `/api` relativo y rewrite Vercel.
- [x] Frontend no guarda tokens en `localStorage` (cubierto por 006 / Logto SDK en memoria).
- [ ] (Solo si se adopta cookie/BFF) Implementar flujo server-side de sesi?n/cookies + CSRF; adaptar frontend y tests e2e.

## Fase 3 - Abuso de endpoints de negocio / observabilidad ? separado de auth local
> El rate/abuso de login lo gestiona Logto (IdP); ShopStack no expone login local.

- [ ] M?tricas (Micrometer) para 401/403/429/webhook inv?lido/fallos JWT (complementa logs ya entregados).
- [ ] Tests concurrencia/race adicionales en flujos cr?ticos (m?s all? de idempotencia webhook).

## Verificaci?n
- [ ] `pnpm verify` verde por fase (pendientes futuras).
