# Tareas - 011 Security hardening backlog

## Pendiente
- [x] Fail-fast de secretos/config cr?ticos en entorno desplegado (JWT interno si aplica, webhook, OIDC/M2M cuando est? habilitado). (`DeployedSecretsGuard`, perfil no local/test)
- [ ] Auditor?a endpoints con ID y cobertura de ownership completa.
- [ ] Ampliar tests automatizados cross-user (404/403, sin mutaci?n) al resto de recursos sensibles.
- [ ] ADR: BFF-lite por `vercel.json` rewrite `/api/(.*)` -> Render (sin Functions) + modelo de sesi?n/transporte.
- [ ] ADR espec?fico (si se elige cookie/BFF con Logto): integraci?n Logto + BFF + CSRF + cookies HttpOnly/SameSite/Secure + logout/revocaci?n.
- [ ] (Solo si se adopta cookie/BFF) Cambiar frontend prod a `/api` relativo y rewrite Vercel.
- [ ] (Solo si se adopta cookie/BFF) Implementar flujo server-side de sesi?n/cookies + CSRF; adaptar frontend y tests e2e.
- [ ] M?tricas (Micrometer) para 401/403/429/webhook inv?lido/fallos JWT (complementa logs ya entregados).
- [ ] Tests concurrencia/race adicionales en flujos cr?ticos.

## Verificaci?n
- [ ] `pnpm verify` verde por fase.
