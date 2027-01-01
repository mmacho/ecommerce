---
name: workflow-create-plan
description: Create a small phased implementation plan for work that does not require OpenSpec. Use for small refactors/bugfixes where a lightweight plan helps; escalate to OpenSpec for non-trivial features or contract/DB/security/module changes.
---

# Create Plan (ShopStack, lightweight)

## When to use
- Small bugfix/refactor/tech debt with limited scope.
- **Do NOT use** for non-trivial features or changes touching API contract, DB/Flyway, security/auth, module boundaries/events, or cross-cutting behavior. Use `workflow-openspec-sdd` instead.

## Workflow
1. Confirm the task and constraints. Read relevant `AGENTS.md` and code.
2. Propose 1-3 phases (vertical slices). Phase 1 must give early feedback/value.
3. For each phase list: objective, files/areas, public contracts touched (if any), tests/checks.
4. Ask for confirmation before writing the plan file.
5. Save to `.agents/plans/<yyyy-mm-dd>-<slug>/<yyyy-mm-dd>-<slug>-plan.md` (create dir if needed).
6. Stop after creating plan. Suggest next step: implement phase 1 with `workflow-implement-plan-phase`.

## Plan format
See `references/plan-guidelines.md`. Keep it short, executable, and verifiable. 

## Guardrails
- No speculative phases. No "big bang".
- Every phase ends with verification (`pnpm verify` or narrowest relevant command) and a review stop.
- No auto-commit. No push.