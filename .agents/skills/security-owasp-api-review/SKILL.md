---
name: security-owasp-api-review
description: Run an OWASP API security review for ShopStack (Spring Boot REST/OpenAPI, JWT, ownership/BOLA, rate limits). Use when adding/changing /api endpoints, auth/authorization, payments/webhooks, request validation, OpenAPI security, or before release of API changes. Do not use for generic UI styling or non-API refactors.
---

# OWASP API Security Review (ShopStack)

## Reference (pinned)
- Playbook: `OWASP/secure-agent-playbook` commit `65d4efd2cd0b081d52101e9708792b944e4ddebb` (2026-10-15, v0.2.11 line).
- Play: `plugins/code-security-skills/plays/api-security-review.md` (OWASP API Security Top 10:2023).
- Output format: `docs/security/reviews/TEMPLATE-owasp-agentic-review.md`.

## When / triggers
- New/changed controller, request DTO, authZ rule, ownership check, webhook, payment/order/cart/notification endpoint.
- OpenSpec change touching auth, pagos, webhooks, exposición API, o config de seguridad.
- Pre-release API audit.

## Context to load (minimum)
- `AGENTS.md` + `apps/backend/AGENTS.md` + active OpenSpec change.
- Diff/scope paths only (controller, use case, DTO, security config, tests, `openapi.json`).
- Repo invariants: default-deny, stateless JWT, no entity leaks, DTO+Bean Validation, If-Match/ETag for versioned mutations, ProblemDetail errors, no secrets/PII in logs.

## Procedure (reproducible)
1. Declare scope: endpoints/files, commit SHA, playbook SHA, reviewer/agent.
2. Read the upstream play `api-security-review.md` and follow its checklist; adapt to Spring/ShopStack (do not invent evidence).
3. Check API1-API10 with focus on:
   - BOLA/ownership (user-scoped queries) and BFLA/role checks.
   - Mass assignment (DTOs only) and resource consumption (pagination/rate limits/body size).
   - Auth/JWT/M2M config and business-flow abuse (idempotency/state transitions).
   - Misconfig (CORS/actuator/swagger), inventory (OpenAPI drift/dead endpoints), unsafe webhook/third-party input.
4. For each candidate finding capture evidence (`file:line`, endpoint, request/response behavior, test gap). No evidence => hypothesis/not-confirmed.
5. Write report to `docs/security/reviews/YYYY-MM-DD-api-<scope>.md` using template.
6. Map confirmed findings to follow-up (task/issue/OpenSpec change) by severity.

## ShopStack-specific checks
- Ownership: resource reads/mutations scoped by current user (`Jwt`/`CurrentUser`), no IDOR/BOLA; prefer 404 to avoid existence leak where appropriate.
- Versioned mutations require `If-Match`; missing 428, malformed 400, stale 412, business conflict 409.
- Public allowlist remains minimal; `/mcp/**` authenticated when enabled.
- Webhooks: signature/secret validated, constant-time compare, replay/abuse considered.
- OpenAPI + runtime behavior aligned; regenerate/check contract when endpoint changes.

## Guardrails
- Do not weaken tests, auth, validation, or CORS to "fix" a finding.
- Do not report speculative issues as confirmed.
- Keep deterministic gates authoritative: run relevant tests and `pnpm verify` for real code changes.