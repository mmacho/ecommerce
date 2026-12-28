---
name: workflow-ub-discipline
description: Apply Uncle Bob ub-mode discipline adapted to this repo (Java/Maven/Spring Boot + Angular). Use when implementing/refactoring code and you need TDD, root-cause fixes, small verifiable steps, or to satisfy quality gates (JaCoCo/PMD/CPD/PIT/SpotBugs).
---

# UB Discipline (adapted for ShopStack)

Source baseline: https://github.com/unclebob/ub-mode (discipline). Tool mapping adapted to this stack.

## Workflow
1. **First make it work**: smallest change that solves the problem; no speculative abstraction.
2. **Then make it right**: refactor with tests green; keep behavior pinned.
3. **Practice**: small verifiable steps, clear evidence (`pnpm verify` / targeted tests).

## TDD (default)
- Red: write/adjust a failing test for the behavior.
- Green: minimal implementation.
- Refactor: improve structure only with tests green.
- If a test is not honest/practical, do not fake it; explain and cover at the right level.

## Design rules (apply pragmatically)
- One decision in one place (no duplicated business rules).
- Validate at boundaries; keep domain/service logic clear.
- Prefer simple types/DTOs; avoid illegal states where cheap.
- Idempotency for commands/events/handlers that can replay.
- Do not share mutable state across concurrent writers without coordination.
- Fix root cause; do not hide failures.

## Quality gates mapping (ub-mode -> Maven)
- **Crapper (CRAP < 10, practical)**: JaCoCo coverage gate + PMD `CyclomaticComplexity`/`CognitiveComplexity` rules.
- **Dryer (duplication)**: PMD CPD (`cpd-check`).
- **Mutator**: PIT (`pitest-maven`, profile `mutation`).

## When a gate fails
- Do not weaken thresholds/rules to pass.
- Reduce complexity by extracting cohesive methods.
- Remove duplication by extracting shared logic (only when real duplication).
- For PIT survivors: add behavior test or delete dead code (only if truly dead).

## Evidence
- Report what changed, why, tests run, and gate result.
