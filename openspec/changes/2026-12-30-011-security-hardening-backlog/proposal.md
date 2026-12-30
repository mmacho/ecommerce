# 011 - Security hardening backlog

## Why
009 (phase 1) delivered baseline hardening (CSP/headers, rate limits, page-size cap, security logs, BOLA/idempotency tests) and was archived. Remaining hardening items need a tracked follow-up.

## Scope
- Fail-fast de secretos/config cr?ticos en entorno desplegado (JWT interno si aplica, webhook, OIDC/M2M cuando est? habilitado).
- Auditor?a BOLA/BFLA completa + ampliar tests cross-user (404/403, sin mutaci?n) a recursos sensibles restantes.
- ADR BFF-lite (`/api` rewrite Vercel -> Render) y decisi?n sesi?n/transporte.
- ADR espec?fico si se adopta cookie/BFF con Logto (CSRF, cookies HttpOnly/SameSite/Secure, logout/revocaci?n).
- M?tricas Micrometer para 401/403/429/webhook inv?lido/fallos JWT (complementa logs).
- Tests de concurrencia/race adicionales en flujos cr?ticos.

## Out of scope
- Reintroducir auth local (obsoleta por 006/Logto).
