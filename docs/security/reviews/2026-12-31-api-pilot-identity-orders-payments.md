# OWASP Agentic Security Review — API pilot (identity/orders/payments)

## Metadata
- Date: 2026-12-31
- Repo commit (SHA): `b1524874da354b695385dafcde5ec9797d6230f1`
- Branch/worktree: `docs/013-owasp-agentic-security` (temp worktree)
- Reviewer: agent (opencode)
- Playbook: `OWASP/secure-agent-playbook` @ `65d4efd2cd0b081d52101e9708792b944e4ddebb` (v0.2.11 line, 2026-10-15)
- Play(s): `plugins/code-security-skills/plays/api-security-review.md` (OWASP API Security Top 10:2023)
- Scope: sampled sensitive endpoints/handlers in `identity` (BFF/me/e2e), `orders` (get/list/place/cancel), `payments` (get/simulate/webhook). Focus: BOLA/ownership, authZ surface, webhook trust, idempotency/state mutation guards.
- Out of scope: full endpoint inventory, dynamic testing, rate-limit runtime verification, frontend, full DB/config review, MCP runtime.

## Context loaded
- Rules/skills: `AGENTS.md`, `apps/backend/AGENTS.md`, `.agents/skills/security-owasp-api-review/SKILL.md`
- Contracts/config: controller/handler code paths listed below
- Notes: evidence-based spot check (static code reading). No exploit execution.

## Checks executed
| Check | Command / Method | Result | Notes |
|---|---|---|---|
| Deterministic gate | `pnpm verify` | NOT RUN | Pilot review only; no product code changed. |
| OWASP API play procedure (spot check) | manual static review of selected endpoints | DONE (sampled) | Not exhaustive. |
| Ownership/BOLA evidence | `rg` + code read | PASS (sampled) | Orders/payments enforce requester checks. |
| Webhook secret validation | code read | PASS | Constant-time compare used. |

## Findings summary
- Confirmed: Critical 0 / High 0 / Medium 0 / Low 0 / Info 2
- Hypotheses (needs evidence): 1
- Not applicable / no evidence: 0

## Findings

### [INFO] Ownership enforced on sampled order/payment resources
- Status: Confirmed (positive control)
- ID: `OWASP-API-PILOT-001`
- OWASP: API1:2023 Broken Object Level Authorization
- CWE: CWE-639 (control observed)
- OpenCRE: N/A
- Location: `apps/backend/src/main/java/com/shopstack/orders/internal/application/OrderAccess.java:16`, `apps/backend/src/main/java/com/shopstack/orders/internal/application/getorder/GetOrder.java:20`, `apps/backend/src/main/java/com/shopstack/orders/internal/application/cancelorder/CancelOrder.java:27`, `apps/backend/src/main/java/com/shopstack/payments/internal/application/get/PaymentIntentReader.java:23`, `apps/backend/src/main/java/com/shopstack/payments/internal/application/simulate/PaymentIntentSimulator.java:26`
- Evidence:
  ```text
  OrderAccess.findForRequester(...) throws Forbidden when non-admin requester != owner.
  PaymentIntentReader/Simulator throw "You cannot inspect/operate another user's payment." on owner mismatch.
  Controllers pass CurrentUser.id()/isAdmin() from JWT.
  ```
- Impact: Reduces BOLA/IDOR risk on sampled endpoints.
- Remediation: Keep this pattern for any new resource-by-id endpoint; add tests for 403/404 + no mutation on cross-user access.
- Confidence: High
- Follow-up: none.

### [INFO] Payment webhook uses constant-time secret comparison
- Status: Confirmed (positive control)
- ID: `OWASP-API-PILOT-002`
- OWASP: API2:2023 Broken Authentication / API8:2023 Security Misconfiguration
- CWE: CWE-208 mitigation observed
- OpenCRE: N/A
- Location: `apps/backend/src/main/java/com/shopstack/payments/internal/web/webhook/HandlePaymentWebhookController.java:31`, `apps/backend/src/main/java/com/shopstack/payments/internal/application/webhook/PaymentWebhookProcessor.java:33`
- Evidence:
  ```text
  Controller requires X-Webhook-Secret header and passes it to handler.
  Processor compares with MessageDigest.isEqual(...) and rejects invalid secret with Forbidden.
  ```
- Impact: Reduces trivial secret-guessing/timing leak risk for webhook endpoint.
- Remediation: Keep secret in env/secret manager; consider signature+timestamp/replay protection if provider supports it.
- Confidence: High
- Follow-up: verify replay/idempotency semantics for real provider integration.

### [HYPOTHESIS] Order ownership denial returns 403 (existence oracle trade-off)
- Status: Hypothesis
- ID: `OWASP-API-PILOT-003`
- OWASP: API1:2023 BOLA (information disclosure aspect)
- CWE: CWE-639 / CWE-203 (potential)
- OpenCRE: N/A
- Location: `apps/backend/src/main/java/com/shopstack/orders/internal/application/OrderAccess.java:18`
- Evidence:
  ```text
  if (!admin && !order.getUserId().equals(requesterId)) {
      throw new ApiException.Forbidden("You cannot access another customer's order.");
  }
  ```
- Impact: Returns 403 (not 404) for existing foreign-owned order IDs; may confirm resource existence. Risk depends on ID unpredictability (UUIDv7) and threat model.
- Remediation: Decide policy explicitly: keep 403 for UX clarity or switch to 404 for existence hiding; align AGENTS/docs/tests consistently.
- Confidence: Medium
- Follow-up: confirm product/security policy; if 404 preferred, change handler + tests/docs.

## Limitations
- Sampled review only; no full controller/DTO/auth-config sweep.
- No runtime auth tests executed (e.g. missing/expired JWT, CORS preflight, rate limit behavior).
- Did not review idempotency persistence/uniqueness for place-order in depth.
- Did not review BFF cookie/CSRF flows in this pilot.

## Reproduction notes
- `rg -n "class .*Controller|@...Mapping" apps/backend/src/main/java/com/shopstack/{identity,orders,payments}/internal/web`
- Inspect: `OrderAccess.java`, `GetOrder*.java`, `CancelOrder.java`, `PaymentIntentReader.java`, `PaymentIntentSimulator.java`, `PaymentWebhookProcessor.java`, `HandlePaymentWebhookController.java`