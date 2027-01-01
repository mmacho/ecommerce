# OWASP Agentic Security Review — Broad pass (API/code/web + SCA/secrets + MCP)

## Metadata
- Date: 2027-01-01
- Repo commit (SHA): `352e15d21557881721c25128ceadef815cea982a`
- Branch/worktree: `docs/014-owasp-security-review-pass` (temp worktree from `origin/main`)
- Reviewer: agent (opencode)
- Playbook: `OWASP/secure-agent-playbook` @ `65d4efd2cd0b081d52101e9708792b944e4ddebb` (v0.2.11 line, 2026-10-15)
- Play(s): `api-security-review`, `code-review-security`/`owasp-top10-web-review` (light), `sca-audit`, `secrets-scan`, `mcp-server-review`
- Scope: backend security config (`SecurityConfig`), all REST controllers inventory, ownership patterns in cart/orders/payments/notifications/identity, webhook, CORS/CSRF/session config, frontend auth storage/sinks, CI/dep manifests, MCP config.
- Out of scope: dynamic DAST/pentest, full git-history secret scan, Maven dependency-check/Trivy execution, full line-by-line review of every use case, runtime rate-limit/load verification.

## Context loaded
- Rules/skills: `AGENTS.md`, `apps/backend/AGENTS.md`, `apps/frontend/AGENTS.md`, `security-owasp-*` skills.
- Code/config: `SecurityConfig.java`, controllers in identity/cart/catalog/orders/payments/notifications, `OrderAccess.java`, payment webhook processor, `application.yml`, frontend `auth.service.ts`, `.env.example`, `.github/workflows/*` presence.
- Notes: static evidence-based pass; no exploit execution.

## Checks executed
| Check | Command / Method | Result | Notes |
|---|---|---|---|
| SCA (Node) | `pnpm audit --prod` | PASS | No known vulnerabilities found. |
| Secret patterns (tracked tree) | `rg` private-key/AWS/GH/Slack/live-key patterns | PASS | No matches. |
| Secret/config review | manual review `.env.example`, `apps/backend/.env.example` | PASS | Placeholders/dev-only values; client ID placeholder fixed previously. |
| SCA (Maven CVE DB) | not executed | NOT RUN | Recommend CI/tooling follow-up (dependency-check/Trivy/SBOM pipeline already exists). |
| API inventory/authz | `rg` controllers + manual review | PASS (sampled controls) | Deny-by-default, explicit allowlist. |
| BOLA/ownership spot check | code read cart/orders/payments/notifications | PASS WITH NOTE | Ownership enforced; orders use 403 (existence oracle trade-off). |
| Raw SQL/injection pattern scan | `rg` for createNativeQuery/jdbcTemplate/string concat patterns | PASS | No obvious raw SQL concatenation. |
| Frontend sink/storage scan | `rg` innerHTML/bypassSecurityTrust/eval/localStorage/sessionStorage | PASS WITH NOTE | No dangerous sinks; localStorage used for E2E-only auth mode. |
| MCP config review | code/config read | PASS | Disabled by default, authenticated when enabled, read-only tool surface. |

## Findings summary
- Confirmed: Critical 0 / High 0 / Medium 0 / Low 1 / Info 4
- Hypotheses (needs evidence): 1
- Not applicable / no evidence: 0

## Findings

### [LOW] E2E auth endpoint allowed by security config but only bean-gated by property
- Status: Confirmed
- ID: `OWASP-BROAD-001`
- OWASP: API8:2023 Security Misconfiguration / API5:2023 Broken Function Level Authorization (defense-in-depth)
- CWE: CWE-284 / CWE-863 (defense-in-depth gap)
- OpenCRE: N/A
- Location: `apps/backend/src/main/java/com/shopstack/identity/internal/config/SecurityConfig.java:284`, `apps/backend/src/main/java/com/shopstack/identity/internal/web/e2e/E2eAuthController.java:21`
- Evidence:
  ```text
  SecurityConfig: .requestMatchers("/api/e2e/auth/**").permitAll()
  E2eAuthController: @ConditionalOnProperty(name="shopstack.e2e.auth.enabled", havingValue="true")
  ```
- Impact: Current runtime is safe when property is false (bean absent => endpoint not exposed). But security allowlist is broader than necessary; a future refactor could accidentally expose an E2E token endpoint.
- Remediation: Also gate the matcher by property/profile or move E2E auth under a clearly non-prod profile/security chain. Keep default false.
- Confidence: High
- Follow-up: small hardening PR.

### [INFO] Deny-by-default security chain with explicit allowlist
- Status: Confirmed (positive control)
- ID: `OWASP-BROAD-002`
- OWASP: API2:2023 / API5:2023 / API8:2023
- CWE: CWE-306 mitigation observed
- Location: `apps/backend/src/main/java/com/shopstack/identity/internal/config/SecurityConfig.java:268`
- Evidence:
  ```text
  CSRF disabled (stateless JWT) + stateless session + CORS configured + explicit permitAll for health/swagger/catalog GET/auth/payment webhook/e2e auth; /mcp/** authenticated with role/scope; anyRequest().authenticated().
  CORS disallows '*' with credentials and exposes only ETag/Location/X-Correlation-Id.
  ```
- Impact: Reduces accidental public exposure.
- Remediation: Keep allowlist minimal; review on every new endpoint.
- Confidence: High

### [INFO] Ownership/BOLA controls present on sampled resource endpoints
- Status: Confirmed (positive control)
- ID: `OWASP-BROAD-003`
- OWASP: API1:2023 BOLA
- CWE: CWE-639 mitigation observed
- Location: `orders/internal/application/OrderAccess.java:16`, `payments/internal/application/get/PaymentIntentReader.java:23`, `payments/internal/application/simulate/PaymentIntentSimulator.java:26`, cart/notification controllers pass `CurrentUser.from(jwt).id()`.
- Evidence:
  ```text
  OrderAccess.findForRequester(...) compares owner vs requester (admin bypass explicit). Payment reader/simulator reject other user's payment. Cart/notification mutations take current user id and If-Match.
  ```
- Impact: Reduces IDOR/BOLA risk.
- Remediation: Keep this pattern; add/keep cross-user tests for every new ID-based endpoint.
- Confidence: High

### [INFO] Webhook secret validated with constant-time comparison
- Status: Confirmed (positive control)
- ID: `OWASP-BROAD-004`
- OWASP: API2:2023 / API8:2023
- CWE: CWE-208 mitigation observed
- Location: `payments/internal/application/webhook/PaymentWebhookProcessor.java:33`
- Evidence:
  ```text
  Invalid webhook secret rejected; constantTimeEquals uses MessageDigest.isEqual.
  ```
- Impact: Reduces timing/leak risk for webhook auth secret.
- Remediation: For real provider, prefer signature+timestamp + replay protection.
- Confidence: High

### [INFO] Frontend has no obvious dangerous DOM sinks; E2E token storage is mode-gated
- Status: Confirmed (positive control / note)
- ID: `OWASP-BROAD-005`
- OWASP: A03:2021 Injection (XSS) / A07:2021 Auth failures
- CWE: CWE-79 mitigation observed
- Location: `apps/frontend/src/app/core/auth/auth.service.ts:16`
- Evidence:
  ```text
  rg found no innerHTML/bypassSecurityTrust/eval. localStorage/sessionStorage used for E2E auth mode (shopstack.e2e.enabled) and redirect path.
  ```
- Impact: Low; E2E mode stores token client-side by design. Production path should remain cookie/BFF or non-E2E.
- Remediation: Ensure e2e auth mode cannot be enabled in production builds/environments.
- Confidence: Medium

### [HYPOTHESIS] Cross-user order access returns 403 (resource existence signal)
- Status: Hypothesis
- ID: `OWASP-BROAD-006`
- OWASP: API1:2023 BOLA (information disclosure aspect)
- CWE: CWE-203
- Location: `apps/backend/src/main/java/com/shopstack/orders/internal/application/OrderAccess.java:18`
- Evidence:
  ```text
  Non-owner gets ApiException.Forbidden("You cannot access another customer's order.") when order exists.
  ```
- Impact: Can confirm existence of an order ID. Practical exploitability limited by UUIDv7 unpredictability and auth.
- Remediation: Decide policy explicitly (403 vs 404) and align AGENTS, tests, and API behavior.
- Confidence: Medium

## Limitations
- Not a full line-by-line audit of all handlers/DTOs/tests.
- No runtime DAST/authz abuse tests executed.
- No Maven CVE database scan (dependency-check/Trivy) executed locally.
- No git history secret scan with gitleaks/trufflehog.
- CI workflow hardening (permissions/pinning/secrets) reviewed only superficially.

## Reproduction notes
- `git rev-parse --short HEAD` => `352e15d`
- `pnpm audit --prod`
- `rg -n "(AKIA...|BEGIN PRIVATE KEY|ghp_|xox...)" .`
- `rg -n "permitAll|requestMatchers|csrf|cors|/mcp" apps/backend/src/main/java/com/shopstack/identity/internal/config/SecurityConfig.java`
- `rg -n "class .*Controller" apps/backend/src/main/java/com/shopstack/*/internal/web`
- `rg -n "innerHTML|bypassSecurityTrust|eval\(|localStorage|sessionStorage" apps/frontend/src`
- Manual reads of SecurityConfig, E2eAuthController, OrderAccess, PaymentWebhookProcessor, cart/notification controllers.