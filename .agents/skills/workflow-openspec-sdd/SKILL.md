---
name: workflow-openspec-sdd
description: Run the OpenSpec spec-driven workflow for this repo. Use when creating or advancing a change (proposal/spec/design/tasks), implementing by spec, verifying, or archiving.
---

# OpenSpec SDD Workflow (ShopStack) — 10/10 baseline

## Official references (source of truth)
- OpenSpec repo/docs: https://github.com/Fission-AI/OpenSpec and https://openspec.dev/docs
- Quickstart: https://openspec.dev/docs/quickstart
- CLI/customization: https://openspec.dev/docs/cli and https://openspec.dev/docs/customize
- Agent skills/customization (Copilot context): https://docs.github.com/es/copilot/concepts/customizations/agent-skills

OpenSpec 2.x model: fluid/iterative, easy, brownfield-friendly. Official workflows include explore/propose/apply/archive (and expanded profile commands like new/continue/ff/verify/bulk-archive/onboard).

## Repo reality (this project)
- OpenSpec artifacts live in `openspec/`: `project.md`, `changes/<id>/...`, `specs/<capability>/spec.md`.
- This repo uses a **custom repo-delta skill** (`workflow-openspec-sdd`) instead of generated OpenSpec command skills under `.agents/skills/`.
- Spec language in this repo is Spanish; normative keyword is **DEBE** (accepted equivalent of SHALL). `openspec validate` may warn about missing English SHALL; that warning is expected when DEBE is used consistently.

## When to use
Any non-trivial change: endpoint/screen, schema change, security rule, architecture/module boundary, contract change. Skip only trivial typo/dependency bump (and still keep gates green).

## The loop (never skip)
1. **Proposal** -> `openspec/changes/<id>/proposal.md`
   - Why now, what changes, capabilities affected, impact (modules, DB, contract, UI, security), rollout/risks.
   - Explicit out-of-scope.
2. **Specs** -> `openspec/changes/<id>/specs/<capability>/spec.md` (delta per capability)
   - `## ADDED|MODIFIED|REMOVED Requirements`
   - `### Requirement: ...` with normative sentence (**DEBE**).
   - `#### Scenario:` with WHEN/THEN (and AND). Cover happy path + error paths (400/401/403/404/409/412/428/429 as applicable).
3. **Design** -> `design.md`
   - Context, decision, alternatives rejected, trade-offs, failure mode, observability/operational impact.
   - Link ADR in `docs/adr/` when decision outlives the change.
4. **Tasks** -> `tasks.md`
   - Small verifiable checkboxes grouped by area (backend/frontend/e2e/docs/infra). Include tests and verification.
5. **Implementation** -> one task at a time; keep spec open; TDD red-green-refactor.
6. **Verification** -> tests + `pnpm verify`; tick tasks only when scenario/behavior is covered.
7. **Archive** -> after review: `openspec archive <id>` (moves change to `openspec/changes/archive/` and merges deltas into `openspec/specs/`).

## Quality bar
- One requirement = one observable behavior (not implementation detail).
- Scenarios are executable/test-shaped.
- Security/authorization, idempotency, concurrency (`If-Match`/412/428), and error contracts are explicit when relevant.
- No "etc.", no vague "should work".
- Keep `project.md` conventions (modules, stack, contract/DB rules) aligned.

## Anti-vibe-coding (required in design/ADR)
- Alternatives rejected and why.
- Failure mode of chosen option.
- What to measure in production.
- Learning simplification vs production-ready.

## Agentic/tooling notes
- If using official OpenSpec CLI: `openspec init` (setup), `openspec update` (refresh agent instructions/skills), `openspec config profile` (workflow profile). Do not blindly overwrite repo-custom rules.
- Prefer deterministic artifacts in git over chat-only decisions.
- MCP: not required for OpenSpec.

## Checklist
[ ] proposal (impact + out of scope)  [ ] delta specs (DEBE + scenarios incl. errors)  [ ] design (alternatives/trade-offs/failure mode)  [ ] tasks verifiable  [ ] tests per scenario  [ ] `pnpm verify` green  [ ] ADR if needed  [ ] archive when complete
