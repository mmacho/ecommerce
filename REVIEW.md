# Review checklist (ShopStack)

Use this checklist for human/agent PR review. Source of truth: `AGENTS.md` (and nearest scope `AGENTS.md`).

## Scope & spec
- [ ] Change is covered by an OpenSpec change/spec/task (or explicitly trivial).
- [ ] Scope is minimal; no unrelated refactors, no generated-file hand edits, no secrets.
- [ ] Relevant `tasks.md`/docs updated when behavior or decisions changed.

## Correctness (TDD)
- [ ] Tests added/updated first for behavior changes (red -> green -> refactor).
- [ ] Happy path and edge/error paths covered (400/401/403/404/409/412/428 as relevant).
- [ ] Critical flows have an independent behavior oracle (OpenSpec/contract examples) + real-chain `*IT` (HTTP + security + DB/Testcontainers) covering happy path and negative matrix.
- [ ] No tests skipped/disabled; no gates weakened; no coverage/budget thresholds lowered.

## Backend (Spring Boot / Modulith)
- [ ] Modulith boundaries respected (no cross-module `internal` imports; API/events only).
- [ ] Controller is thin (`controller -> handler/use case -> domain/repo`); no business logic in controller/listener/MCP adapter.
- [ ] DTOs/records at boundaries; no JPA entity leak in API responses.
- [ ] Validation at boundaries (`@Valid`/Bean Validation) and safe RFC 9457 `ProblemDetail` errors.
- [ ] Versioned mutations enforce `If-Match`; missing -> 428, malformed -> 400, stale/mismatch -> 412, business conflict -> 409.
- [ ] Flyway migration additive/immutable; indexes/constraints/DDL aligned with entities.
- [ ] Events/listeners idempotent when applicable; outbox/event flow preserved.

## Frontend (Angular 22)
- [ ] Signals/resource/httpResource patterns; no `any` (prefer `unknown` + narrowing).
- [ ] API types from generated schema; contract changes regenerated (`openapi.json` + `schema.d.ts`), not hand-edited.
- [ ] a11y, loading/empty/error states, and stable `data-testid` selectors covered.

## Security & quality
- [ ] No secrets/PII/tokens in code/logs.
- [ ] AuthN/AuthZ/ownership checked server-side.
- [ ] CORS/headers/error responses remain safe and consistent.
- [ ] `pnpm verify` green (format/lint/tests/coverage/SpotBugs/PMD/build/OpenAPI drift).
- [ ] Mutation testing (when run): `.\mvnw.cmd -B -ntp test-compile org.pitest:pitest-maven:mutationCoverage -P mutation` (profile `mutation`, PIT). Do not weaken thresholds.

## PR / evidence
- [ ] PR explains why + what changed (not just commit list).
- [ ] Verification is honest: commands actually run + what was not checked.
- [ ] Evidence included when applicable (UI before/after, flow, architecture diagram, API request/response); N/A justified.
- [ ] Risk/rollback stated; deploy steps included when manual action is needed.

## Docs / agentic config
- [ ] ADR added for non-trivial architectural decision.
- [ ] README/AGENTS/skills updated only when needed (no duplication).
- [ ] If agentic config changed, keep OpenCode/Codex/AGENTS/skills consistent.
- [ ] If AGENTS/skills/MCP/evals changed, record 1-2 reviewed golden tasks (`evals/agentic/golden-tasks.json`) with pass/fail.
