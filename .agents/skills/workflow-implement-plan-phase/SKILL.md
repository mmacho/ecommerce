---
name: workflow-implement-plan-phase
description: Implement exactly one next phase/task from an OpenSpec tasks.md or a lightweight .agents/plans plan, then stop for review. Use when executing planned work incrementally without auto-committing.
---

# Implement Plan Phase (ShopStack)

## Critical rules
- Implement **ONLY ONE** phase/task group per invocation.
- **Never commit/push automatically.** Suggest commit messages only when asked or at stop.
- Stop after phase verification/report for user review.

## Source selection (OpenSpec-first)
1. If user specifies a plan/tasks file, use it.
2. Else if there is an active OpenSpec change under `openspec/changes/<id>/tasks.md` with unchecked tasks, use that (prefer the change the user is working on).
3. Else use a lightweight plan in `.agents/plans/*/*-plan.md`.
4. If no source exists: ask user; for non-trivial work recommend `workflow-openspec-sdd` (or `workflow-create-plan` only for small non-OpenSpec work).

## Workflow
1. Read the plan/tasks and relevant AGENTS/skills.
2. Identify the **next phase** = first phase/section with at least one unchecked `- [ ]` item. If none, report all complete.
3. Implement only that phase (TDD: red->green->refactor when code behavior changes).
4. Run narrowest relevant verification; before claiming green run `pnpm verify` when required by scope/risk.
5. Update the plan/tasks checkboxes for completed items only; add/update a short "Next step" note if present.
6. **STOP.** Report: what changed, files, commands run + exit/result, risks, next unchecked phase. Suggest 1-3 Conventional Commit messages (do not commit).

## Escalation guardrail
If executing a lightweight plan and scope expands to API contract, DB/Flyway, security/auth, module boundaries/events, or non-trivial product behavior: stop and recommend OpenSpec change.

## Verification discipline
- Never say "green" unless command actually exited 0.
- Do not weaken tests/gates.
- For contract changes follow backend/frontend contract flow (OpenAPI + schema.d.ts + drift).