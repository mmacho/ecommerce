# Tareas - 009 Security hardening

> Estado: **parcial/plan abierto**. Base de seguridad existente (JWT stateless, CORS por env, rate limit global configurable, secretos por env, ProblemDetail). Las tareas abajo siguen como backlog de hardening.

## Fase 0 - Baseline
- [ ] Añadir headers de seguridad en `vercel.json` (CSP/HSTS/XCTO/Referrer-Policy/Permissions-Policy/frame).
- [ ] Añadir `SWAGGER_ENABLED` (default true demo) y documentar uso prod.
- [ ] Cap de paginación (`max-page-size`) y tests.
- [ ] Rate limit por rutas sensibles + respuesta 429 ProblemDetail; tests.
- [ ] Fail-fast de secretos en entorno desplegado.

## Fase 1 - BOLA/BFLA
- [ ] Auditoría endpoints con ID y cobertura de ownership.
- [ ] Tests automatizados cross-user (404/403, sin mutación).

## Fase 2 - BFF/Auth (diseño previo)
- [x] Validar viabilidad Vercel Hobby/free (MCP): viable; project routes 0/100.
- [ ] ADR: BFF-lite por `vercel.json` rewrite `/api/(.*)` -> Render (sin Functions) + modelo cookie/refresh/CSRF.
- [ ] Cambiar frontend prod a `/api` relativo y rewrite Vercel.
- [ ] Implementar refresh rotativo server-side + cookie HttpOnly + revocación/logout.
- [ ] Adaptar frontend (memoria, no localStorage) y tests e2e.

## Fase 3 - Abuso/observabilidad
- [ ] Métricas/logs seguridad (sin PII/secrets).
- [ ] Límites intentos login.
- [ ] Tests concurrencia/idempotencia.

## Verificación
- [ ] `pnpm verify` verde por fase.
