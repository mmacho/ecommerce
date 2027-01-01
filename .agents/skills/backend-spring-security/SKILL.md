---
name: backend-spring-security
description: Implement or review backend security in this repo (Spring Boot 4 / Spring Security 7, stateless JWT resource server). Use when changing authentication, authorization, roles/ownership, CORS/CSRF, /mcp auth, 401/403/428/412 behavior, or security tests.
---

# Spring Security (ShopStack) — 10/10 baseline

## Stack & official references (source of truth)
- Spring Boot 4.2 + Spring Security 7 (servlet). Prefer official docs over memory:
  - Servlet architecture / filter chain: https://docs.spring.io/spring-security/reference/servlet/architecture.html
  - Authorize HTTP requests: https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html
  - Method security: https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html
  - OAuth2 Resource Server JWT: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html
  - CORS: https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html
  - CSRF (when to disable): https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
  - Security testing (`jwt()`/`@WithMockUser`): https://docs.spring.io/spring-security/reference/servlet/test/index.html
- OWASP API Security Top 10 (2023): https://owasp.org/API-Security/editions/2023/en/0x11-t10/
- OWASP ASVS / Cheat Sheet Series (AuthZ, JWT, CSRF, Mass Assignment, Logging): https://cheatsheetseries.owasp.org/
- INCIBE desarrollo seguro / APIs: https://www.incibe.es/

## Non-negotiable invariants
- Stateless JWT resource server (`SessionCreationPolicy.STATELESS`), `httpBasic`/`formLogin` disabled.
- CSRF disabled **only** because auth is stateless bearer JWT (no cookie session auth). Re-enable/reassess if cookie auth is added.
- Deny by default: `anyRequest().authenticated()`; allowlist is minimal and explicit.
- Public allowlist only: `/api/auth/**`, actuator health, swagger/OpenAPI, `GET /api/products/**`, `GET /api/categories/**`, `POST /api/payments/webhook` (secret-validated in handler). Everything else authenticated.
- BFF/OIDC/session/CSRF flows are business use cases too: use command/query + handler (no generic application service bucket).
- `/mcp` and `/mcp/**` require authentication when MCP is enabled; MCP disabled by default (`shopstack.mcp.enabled=false`).
- JWT: fixed HS256 decoder (`NimbusJwtDecoder.withSecretKey(...).macAlgorithm(HS256)`), secret >= 32 bytes, env-injected; never accept `alg` from token header.
- M2M (optional, disabled by default): when `app.security.m2m.enabled=true`, trust an external OIDC issuer (`app.security.m2m.issuer`) via JWKS and validate audience (`app.security.m2m.audience`). Map external `scope`/`scp` to `SCOPE_*`. Keep ShopStack user JWT flow unchanged. Never accept untrusted issuer/audience.
- No secrets/PII/tokens in logs. Errors are RFC 9457 ProblemDetail; no stack traces / internal messages to clients.

## Endpoint change workflow (fail-closed)
1. Classify endpoint: public / authenticated / role-based (`ADMIN`/`USER`) / ownership-scoped.
2. Add/confirm `SecurityFilterChain` rule (minimal allowlist) **and** method/service guard when needed (`@PreAuthorize`/ownership check).
3. Controller binds request DTO (record + Bean Validation), never JPA entity. Service/handler receives command/query record with validated fields.
4. Service enforces ownership/BOLA before mutation/read of protected resources (`findByIdAndUserId` or explicit ownership check). **Always return 404 Not Found** (same message) when the resource is missing OR belongs to another user — do not return 403 for cross-user resource IDs (403 is for role/permission denials, not existence confirmation).
5. Versioned-state mutation: require `If-Match` (ETag from GET/mutation response); parse with `Etags.parseIfMatch`; pass `expectedVersion`; enforce in handler/use case. Missing -> 428, malformed -> 400, stale/race -> 412, business conflict -> 409.
6. Tests: unauthenticated -> 401; other user's resource id -> 404 (no existence leak) with no state change; admin-only / missing scope -> 403; missing/malformed If-Match -> 428/400 when applicable.

## API attack checklist (OWASP API Top 10 2023 + real API abuse)

### API1 BOLA / IDOR
- Never trust IDs from path/body/query for authorization. Derive actor from `Jwt`/`CurrentUser`; scope DB queries by owner.
- **No existence oracle:** return **404 Not Found** (same message as missing) when the resource belongs to another user. Do not return 403 for cross-user resource IDs. Use 403 only for role/permission denials (admin-only, invalid webhook secret, missing scope).
- Tests: other user's resource id -> 404 (same as missing) and no state change.

### API2 Broken Authentication
- Access tokens short-lived (`app.security.jwt-ttl`), strong secret (>= 32 bytes), env/secret manager in prod.
- Fixed decoder algorithm (HS256 here); do not trust token header algorithm.
- Constant-time compare for webhook/shared secrets (`MessageDigest.isEqual`); real providers verify signatures.
- Auth endpoints rate-limited; generic auth failure messages (no user enumeration). Log auth failures without secrets.

### API3 Broken Object Property Level Authorization / Mass Assignment
- Request DTO records only; never bind request JSON to JPA entity.
- Server computes privileged fields (role, owner, totals, status, price). Ignore client-sent privileged values.
- Response DTOs expose only needed fields; no entity/ internal ID leakage beyond contract.

### API4 Unrestricted Resource Consumption
- Bound inputs: pagination caps, query length, payload size (`spring.servlet.multipart.max-request-size` etc.), timeouts.
- Rate-limit sensitive/expensive endpoints (auth, checkout/payment, search/export). Per-IP minimum (Bucket4j present); prefer per-user/distributed for prod.
- Bounded DB queries + indexes; avoid unbounded list endpoints.

### API5 Broken Function Level Authorization
- Deny-by-default config + explicit allowlist. Method security for sensitive actions.
- Admin actions require `ROLE_ADMIN`; role hierarchy `ROLE_ADMIN > ROLE_USER` (centralized in `UserRole.roleHierarchy()`).
- Do not expose internal/debug endpoints without auth.

### API6 Unrestricted Access to Sensitive Business Flows
- Server-side business rules only (stock, totals, ownership, status transitions).
- Idempotency keys for create/checkout/payment; unique constraints/conditional updates for one-time operations.
- Concurrency/race tests for parallel requests.

### API7 SSRF
- No user-controlled URL fetches by default. If required: https allowlist, DNS+IP validation (block loopback/link-local/private/metadata), no redirects, strict timeouts, egress allowlist.

### API8 Security Misconfiguration
- No secrets in repo/logs; prod secrets env/secret manager. Config via typed `@ConfigurationProperties` records (`@Validated`, `@DefaultValue` where safe).
- CORS explicit origins (no `*` when credentials allowed), explicit methods/headers; expose only needed headers (`ETag`, `Location`, `X-Correlation-Id`). Add new browser-sent headers (e.g. `If-Match`) to allowed headers when introduced.
- Actuator minimal; swagger public only when intended. HSTS/CSP/X-Content-Type-Options/frame protections at edge/proxy.

### API9/API10 Improper Inventory / Unsafe Consumption
- OpenAPI is contract (`OpenApiConfig` server stable, `apps/backend/openapi.json` committed); keep CI drift check green.
- Remove dead/debug endpoints; version/deprecate intentionally; authZ on every versioned endpoint.
- Validate/limit third-party/webhook inputs; verify signatures; treat external data as untrusted.

### Injection / logging / data exposure
- Parameterized JPA/Specifications only; never concatenate SQL/JPQL with user input.
- No tokens/secrets/card data/full PII in logs. Correlation IDs OK.
- Do not leak internal exception messages/stack traces in ProblemDetail.

## Repo patterns
- Security config: `identity.internal.config.SecurityConfig` (SecurityFilterChain, JWT encoder/decoder, CORS, role hierarchy). Typed config: `SecurityProperties`, `CorsProperties`, `AdminBootstrapProperties`.
- Principal: `shared.security.CurrentUser.from(Jwt)`; never trust user IDs from body for ownership.
- Errors: `ApiException.*` -> RFC9457 ProblemDetail via `GlobalExceptionHandler`.
- CORS: keep allowed/exposed headers in sync with real client behavior (`If-Match`/`ETag` required for optimistic concurrency).
- M2M config: `app.security.m2m.enabled=false` by default; env vars `M2M_ENABLED`, `M2M_ISSUER`, `M2M_AUDIENCE`. Decoder is multi-issuer only when enabled (ShopStack HS256 + external OIDC JWKS). `CurrentUser.from` falls back to `SystemActors.SYSTEM_USER_ID` for non-UUID M2M subjects (auditing-safe); do not grant M2M scopes to user-owned endpoints unless explicitly designed.
- Logto user login (POC): external user tokens (non-UUID subject, no `client_id`) are provisioned/linked by `external_issuer+external_subject` and JWT `sub` is rewritten to internal UUID. Roles come from `roles` claim array / `role` claim; fallback is safe default (`USER`) unless explicitly configured.
- BFF cookie/session auth (when used): session lookup must be **read-only** (`@Transactional(readOnly = true)`) and must not mutate versioned session entities on every request. Per-request `touch()` on a `@Version` row causes optimistic-lock conflicts under parallel SPA requests. If last-seen tracking is needed, use throttled native/bulk update. Add a real integration test (`@SpringBootTest` + `@AutoConfigureMockMvc` + Testcontainers) that authenticates with the session cookie through the full filter chain, plus a parallel-request regression test.

## Tests (minimum)
- `@SpringBootTest`/MockMvc: unauthenticated protected endpoint -> 401; forbidden -> 403.
- WebMvc slice (`@WebMvcTest`, `addFilters=false`): validation/If-Match mapping with `@Import(GlobalExceptionHandler.class)`; when controller needs `@AuthenticationPrincipal Jwt`, register `AuthenticationPrincipalArgumentResolver` and set a test `Jwt` in `SecurityContextHolder`.
- Module/integration tests: ownership/BOLA, idempotency, race/concurrency, webhook secret validation.
- New auth mechanism (cookie/session filter, OIDC flow, token exchange, etc.): add real integration test with full security filter chain + real DB (not only mocked unit tests) and a parallel-request regression when request path touches DB.

## Review checklist
`[ ] endpoint classified  [ ] deny-by-default/allowlist minimal  [ ] BOLA/ownership (cross-user => 404, no oracle)  [ ] DTO/no mass assignment  [ ] input bounds/rate limit  [ ] If-Match/ETag for versioned mutation  [ ] 401/403/404/428/400/412 tests  [ ] no secrets/PII logged  [ ] OpenAPI/CORS updated`
