# Cambio 009 - Hardening de seguridad API/web

## Intención
Reducir riesgos OWASP API Top 10 / INCIBE en ShopStack (demo didáctica desplegada en Vercel + Render + Neon) sin romper el flujo didáctico.

## Contexto
- Frontend: Angular SPA en Vercel (`vercel.json` rewrite SPA), proyecto `ecommerce` (Vercel Hobby/free), sin project routes.
- Backend: Spring Boot stateless JWT en Render, PostgreSQL en Neon.
- Hoy frontend llama directo a Render (`environment.production.apiBaseUrl` absoluto) con CORS.
- No es producción real, pero debe enseñar buenas prácticas.

## Decisiones

### Fase 0 - Baseline (gratis)
- Headers de seguridad en `vercel.json`: CSP (compatible SPA), HSTS, X-Content-Type-Options, Referrer-Policy, Permissions-Policy, frame policy.
- `SWAGGER_ENABLED` por env (default `true` en demo). Swagger visible para enseñar; endpoints siguen protegidos por auth real. En prod real se desactiva.
- Cap de paginación (`spring.data.web.pageable.max-page-size` / default) y validación de `size`.
- Rate limit por rutas sensibles (auth, pagos, pedidos/checkout) además de global; in-memory por instancia (demo). Documentar que prod distribuido requiere Redis/gateway.
- Fail-fast si faltan secretos/config críticos en entorno desplegado (JWT interno si aplica, webhook, y config OIDC/M2M cuando esté habilitado).

### Fase 1 - BOLA/BFLA
- Auditoría de endpoints con ID: toda lectura/escritura por recurso filtra por owner o comprueba admin.
- Tests automatizados “otro usuario no accede/no muta” para orders/payments/notifications/cart.

### Fase 2 - Sesión/transporte / BFF Vercel (diseño previo obligatorio)
Separado explícitamente de "auth local" (obsoleto por Logto, ver 006).

**Seleccionado: BFF-lite same-origin en Vercel (viable en Hobby/free, validado con MCP).**

- Validación MCP: team `mmacho` plan hobby, proyecto `ecommerce` SPA estática, project routes `0/100`.
- Vía simple (sin Vercel Functions): rewrite/proxy en `vercel.json`  
  `/api/(.*)` -> `https://shopstack-backend-5dkw.onrender.com/api/$1`
- Frontend prod usa `/api` relativo (`apiBaseUrl: '/api'` o equivalente), mismo origen navegador (vercel.app).
- Efecto: elimina CORS browser-side directo y permite cookies `HttpOnly; Secure; SameSite` en dominio Vercel.
- Fallback solo si hace falta transformar login/refresh/set-cookie: Vercel Functions/Middleware (Hobby, cuotas; revisar Usage > Vercel Functions / Edge Middleware / Fast Data Transfer).
- Riesgo: cambio de modelo auth y despliegue coordinado Vercel/Render. Rollout por pasos.

**Actualización (006, POC Logto) — separación de responsabilidades:**
- **Auth local (obsoleto para este POC):** login/registro propio de ShopStack ya no aplica; lo gestiona Logto (OIDC, Google/email). Frontend sin `localStorage` de tokens (SDK/memoria), backend valida JWT del IdP y provisiona/enlaza usuario interno. Esto cubre la parte de 009 "frontend en memoria, no localStorage".
- **Sesión/transporte (sigue pendiente, decisión aparte):** pasar a cookie/BFF con Logto NO es lo mismo que el refresh token local anterior. Requiere ADR específico (integración Logto + BFF + CSRF + modelo de sesión/cookies) antes de implementar. No se implementa en 006.

### Fase 3 - Abuso de endpoints de negocio / observabilidad
Separado de "auth local" (los intentos de login/registro propios ya no los gestiona ShopStack; la protección de login la provee Logto).

- Rate limit / límites de abuso en endpoints propios sensibles (pagos, checkout/pedidos, webhooks, etc.); no asumir `/api/auth/login` local.
- Métricas/logs de seguridad (401/403/429, webhook inválido, fallos de validación JWT/issuer/audience) sin PII/secretos.
- Tests de concurrencia/idempotencia en flujos críticos (pagos/pedidos/stock).

### Fase 4 - Solo si aparece superficie
- SSRF: no hay fetch a URL de usuario. Si se añade, allowlist https + bloqueo IP privada/metadata + timeout + sin redirects.
- Inventario: mantener OpenAPI drift check y eliminar endpoints muertos.

## Imágenes (change separado)
Feature aparte: subida de imágenes de producto con upload firmado directo a storage.
- **Seleccionado para aprendizaje:** S3-compatible (Cloudflare R2 recomendado) con **presigned URL/PUT** (estándar S3, AWS SDK).
- Alternativa simple: Cloudinary signed upload. Alternativa Azure: Blob Storage SAS.
- Regla: backend genera URL/firma temporal; frontend sube directo; backend guarda solo URL/key validada (dominio/extensión/tamaño/tipo).

## Fuera de alcance
- WAF pago/enterprise.
- MFA/SSO real.
- BFF complejo con funciones si el rewrite/proxy basta.
