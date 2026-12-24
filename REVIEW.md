# Review checklist (ShopStack)

Use this checklist for human/agent PR review. Source of truth: `AGENTS.md`.

## Scope & spec
- [ ] Change is covered by OpenSpec change/spec/task (or explicitly trivial).
- [ ] No unrelated refactors/secrets/generated-file edits.

## Correctness
- [ ] Tests added first (red->green) for behavior change.
- [ ] Edge/error paths covered (400/401/403/404/conflict/idempotency as relevant).
- [ ] No tests skipped/disabled; no gate weakened.

## Backend
- [ ] Modulith boundaries respected (no `internal` cross-module imports).
- [ ] Controller thin; DTO/record response; no entity leak.
- [ ] Validation + `ProblemDetail` errors.
- [ ] Flyway migration additive/immutable; indexes/constraints considered.
- [ ] Events/listeners idempotent when applicable.

## Frontend
- [ ] Signals/OnPush/resource patterns; no `any`.
- [ ] API types from generated schema; regenerate on contract change.
- [ ] a11y states/loading/errors covered.

## Security & quality
- [ ] No secrets/PII in code/logs.
- [ ] AuthZ/ownership checked server-side.
- [ ] `pnpm verify` green (format/lint/tests/coverage/SpotBugs/PMD/build/drift).

## Docs
- [ ] ADR added for non-trivial architectural decision.
- [ ] README/AGENTS/skills updated only when needed (no duplication).