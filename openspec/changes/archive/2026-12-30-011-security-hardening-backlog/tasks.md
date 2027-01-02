# Tareas - 011 Security hardening backlog

## Pendiente
- [x] Fail-fast de secretos/config críticos en entorno desplegado (JWT interno si aplica, webhook, OIDC/M2M cuando está habilitado). (`DeployedSecretsGuard`, perfil no local/test)
- [x] Auditoría endpoints con ID y cobertura de ownership completa (cart/orders/payments/notifications). (cart: sin IDs de recurso ajeno, todo por JWT; orders get/cancel: `OrderAccess` 403; payments get/simulate: 403; notifications mark-read: lookup por id+userId => 404 sin fuga/mutación; webhook: firma)
- [x] Ampliar tests automatizados cross-user (403/404, sin mutación/fuga) al resto de recursos sensibles. (OrderAccess + PaymentIntentReader/Simulator ya cubrían; añadido cancel-order y notification mark-read cross-user sin mutación)
- [x] Métricas (Micrometer) para 401/403/429/webhook inválido/fallos JWT (complementa logs ya entregados) + aserción/test mínimo. (`SecurityMetrics` + entrypoint/accessDeniedHandler + `GlobalExceptionHandler`)
- [x] Tests concurrencia/race adicionales en flujos críticos (stock/estado de pedido) según riesgo. (`OrdersFlowIT.concurrentCheckoutsCannotOversell` ya cubría stock; añadido `concurrentCancelsApplyOnce` => 200/412, estado final CANCELLED y stock liberado una sola vez)

## Hardening auth/transporte (añadido)
- [x] (1) Proxy `/api` mismo origen en Vercel (bajo riesgo, sin cambio de almacenamiento de token): rewrite `/api/:path*` -> backend Render, `apiBaseUrl` relativo en prod, ajustar CSP `connect-src`, validar local/dev/E2E. Mantiene Bearer/JWT en cliente (no mueve tokens a cookie).
- [x] (2) BFF/cookie HttpOnly (gated por ADR, cambio grande): ADR + diseño antes de implementar. Objetivo: tokens server-side, cookie `HttpOnly; Secure; SameSite` de sesión, CSRF, rotación/logout/revocación. Implica flujo Logto confidential client/BFF; frontend deja de leer/guardar JWT en JS. Recomendado solo después de (1) y con decisión explícita. Implementado en PR #28 (`feat/012-bff-cookie-auth`, ADR 0006).

## Verificación
- [x] `pnpm verify` verde por fase.
