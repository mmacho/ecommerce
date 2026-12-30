# Tareas - 009 Security hardening

> Estado: **parcial/plan abierto**. Base de seguridad existente (JWT stateless, CORS por env, rate limit global configurable, secretos por env, ProblemDetail). Las tareas abajo siguen como backlog de hardening.

## Fase 0 - Baseline
- [x] Añadir headers de seguridad en `vercel.json` (CSP/HSTS/XCTO/Referrer-Policy/Permissions-Policy/frame).
- [x] `SWAGGER_ENABLED` se mantiene en `true` por decisión POC (documentado; no best practice prod).
- [x] Cap de paginación (`max-page-size`) y tests.
- [x] Rate limit por rutas sensibles + respuesta 429 ProblemDetail; tests (auth/pagos/orders POST).
- [ ] Fail-fast de secretos/config críticos en entorno desplegado (JWT interno si aplica, webhook, OIDC/M2M cuando esté habilitado).

## Fase 1 - BOLA/BFLA
- [ ] Auditoría endpoints con ID y cobertura de ownership.
- [ ] Tests automatizados cross-user (404/403, sin mutación).

## Fase 2 - Sesión/transporte / BFF (diseño previo) — separado de auth local
> Auth local (login/registro propio) queda obsoleta por 006 (Logto). Esta fase cubre solo sesión/transporte.

- [x] Validar viabilidad Vercel Hobby/free (MCP): viable; project routes 0/100.
- [ ] ADR: BFF-lite por `vercel.json` rewrite `/api/(.*)` -> Render (sin Functions) + modelo de sesión/transporte.
- [ ] ADR específico (si se elige cookie/BFF con Logto): integración Logto + BFF + CSRF + cookies HttpOnly/SameSite/Secure + logout/revocación (no asumir refresh token local de ShopStack).
- [ ] Cambiar frontend prod a `/api` relativo y rewrite Vercel.
- [x] Frontend no guarda tokens en `localStorage` (cubierto por 006 / Logto SDK en memoria).
- [ ] (Solo si se adopta cookie/BFF) Implementar flujo server-side de sesión/cookies + CSRF; adaptar frontend y tests e2e.

## Fase 3 - Abuso de endpoints de negocio / observabilidad — separado de auth local
> El rate/abuso de login lo gestiona Logto (IdP); ShopStack no expone login local.

- [ ] Rate limit por rutas sensibles de negocio (pagos, checkout/pedidos, webhooks) + respuesta 429 ProblemDetail; tests. (complementa rate limit global existente)
- [ ] Métricas/logs seguridad (401/403/429, webhook inválido, fallos JWT/issuer/audience) sin PII/secrets.
- [ ] Tests concurrencia/idempotencia en flujos críticos.

## Verificación
- [ ] `pnpm verify` verde por fase.
