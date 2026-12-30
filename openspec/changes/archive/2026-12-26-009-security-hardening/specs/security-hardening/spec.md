# Especificación - Security hardening

## ADDED Requirements

### Requirement: Security headers baseline
The web deployment SHALL emit baseline security headers (CSP, HSTS, X-Content-Type-Options, Referrer-Policy, Permissions-Policy, frame policy) compatible with the SPA.

#### Scenario: Browser receives security headers
- **WHEN** the frontend is served from Vercel
- **THEN** responses include configured security headers.

### Requirement: Pagination and rate limits
The API SHALL cap pageable size and SHALL rate-limit sensitive endpoints.

#### Scenario: Oversized page request
- **WHEN** a client requests a page size above the configured maximum
- **THEN** the API rejects the request with a 4xx ProblemDetail.

#### Scenario: Sensitive endpoint burst
- **WHEN** a client exceeds the configured rate limit for a sensitive endpoint
- **THEN** the API returns 429 ProblemDetail.

### Requirement: Object ownership (BOLA)
Any endpoint accessing a resource by ID MUST enforce ownership or admin role.

#### Scenario: Cross-user access
- **WHEN** an authenticated user requests another user's resource
- **THEN** the API returns 404/403 and does not mutate state.

### Requirement: BFF same-origin proxy
The production frontend SHALL call the backend through a same-origin Vercel rewrite proxy.

#### Scenario: Browser calls API
- **WHEN** the SPA calls `/api/*` in production
- **THEN** Vercel rewrites the request to the Render backend and the browser sees a same-origin response.

### Requirement: Session/transport hardening design gate (separado de auth local)
Cookie/BFF session-transport changes MUST be documented by ADR before implementation. Local login/auth is obsolete in the 006 Logto POC (handled by IdP), so this requirement covers only session/transport (same-origin proxy, cookies/CSRF) — not IdP login itself.

#### Scenario: Before implementation
- **WHEN** session/transport model changes start
- **THEN** an ADR defines cookie/session/CSRF/revocation/rollout (and how it integrates with Logto).

#### Scenario: Logto IdP (POC 006)
- **GIVEN** login/registro delegado a Logto (OIDC)
- **THEN** el frontend no almacena tokens en `localStorage` (usa SDK/memoria)
- **AND** el backend valida JWT del IdP (issuer/JWKS/audience) y no emite credenciales propias para ese flujo
- **AND** cualquier paso a cookie/BFF con Logto requiere ADR específico (sesión/transporte), separado de auth local.
