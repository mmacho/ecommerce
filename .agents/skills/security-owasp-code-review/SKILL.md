---
name: security-owasp-code-review
description: Run an OWASP code/web security review for ShopStack (Spring Boot backend + Angular frontend). Use when reviewing code for OWASP Top 10 issues, auth/session handling, input validation/output encoding, secrets handling, error/logging safety, or before merging risky changes. Do not use for pure formatting/docs-only edits.
---

# OWASP Code/Web Security Review (ShopStack)

## Reference (pinned)
- Playbook: `OWASP/secure-agent-playbook` commit `65d4efd2cd0b081d52101e9708792b944e4ddebb` (2026-10-15).
- Plays: `plugins/code-security-skills/plays/code-review-security.md`, `plugins/code-security-skills/plays/owasp-top10-web-review.md`.
- Output format: `docs/security/reviews/TEMPLATE-owasp-agentic-review.md`.

## When / triggers
- Changes in auth, validation, file/URL handling, SQL/JPA queries, logging/errors, frontend rendering/storage, security headers/config.
- PR/security audit request ("review for OWASP", "security review").
- Pre-release or periodic review.

## Context to load (minimum)
- `AGENTS.md` + affected area AGENTS (`apps/backend/AGENTS.md` / `apps/frontend/AGENTS.md`).
- Only scoped diff/files; do not load unrelated modules.
- Repo invariants: no entity leaks, ProblemDetail (no stack traces), no secrets/PII/tokens in logs, parameterized queries/Specifications, minimal public surface, Angular strict/no unsafe DOM sinks.

## Procedure (reproducible)
1. Declare scope, SHAs (repo + playbook), play(s), environment/limits.
2. Follow upstream code-review/web-review plays; evaluate OWASP Top 10 categories relevant to touched code.
3. Backend focus: injection, broken access control, auth/token handling, mass assignment, insecure deserialization/config, SSRF/user-controlled URLs, logging/PII, error leakage, security headers/CORS/CSRF assumptions.
4. Frontend focus: XSS/unsafe HTML/DOM sinks, token/session storage exposure, sensitive data in console/storage, auth error handling (401/403/412/428), CSRF/cookie assumptions when BFF used.
5. Record evidence per finding (`file:line`, snippet/behavior, impact). Mark confidence; no evidence => hypothesis.
6. Write report to `docs/security/reviews/YYYY-MM-DD-code-<scope>.md`.

## ShopStack-specific checks
- Spring: controllers thin + DTOs; handlers/use cases enforce business rules; `ApiException`/ProblemDetail; no SQL/JPQL string concat from user input.
- Security: stateless JWT only unless BFF/cookie explicitly designed; `/mcp` auth when enabled; no secrets in repo/logs.
- Angular: no `any` to bypass safety; no raw HTML trust without justification; do not log tokens/secrets; handle 401/403/412/428 predictably.
- Config: CORS explicit origins/methods/headers; secrets from env.

## Guardrails
- Prefer evidence over pattern-matching claims.
- Do not propose disabling security controls. Deterministic gates (`pnpm verify`) remain authoritative.