---
name: workflow-create-rule
description: Turn one convention into a deterministic rule (lint/test/script/check) or a minimal doc when not automatable. Use after correcting an agent or when adding a new repo convention.
---

# Create Rule (ShopStack)

## Goal
Convert one convention into a deterministic guardrail that fails fast, or document why it cannot be automated.

## Workflow
1. **Pin the convention** (one sentence each): what must/must not happen, scope, exceptions, why, good/bad example.
2. **Survey existing tooling** before inventing anything:
   - Java/backend: Spotless/Spring Java Format, Checkstyle, PMD/CPD, SpotBugs, ArchUnit/Modulith tests, JaCoCo, Maven Enforcer, surefire/failsafe, scripts.
   - Frontend: ESLint, Prettier, TypeScript strict, Vitest, Angular build/tests, scripts.
   - Repo/CI: `scripts/*.mjs`, GitHub Actions, OpenAPI drift checks.
3. **Pick first mechanism that covers it exactly** (no guessing):
   1. type/formatter
   2. built-in linter rule
   3. generic configurable rule
   4. ArchUnit/structural test or unit/integration test
   5. repo script/check
   6. custom rule/plugin (only if justified)
4. **Exact or document**: if no mechanism can check it exactly, do not add a fragile heuristic. Write a minimal doc.
5. **Write rule/check**: error for new code; existing violations go to baseline only if mechanism supports it and baseline only shrinks.
6. **Prove red->green**: see it fail on a violation, then pass on compliant code/repo.
7. **Wire it** into the narrowest gate that makes sense (`pnpm verify` / CI) when appropriate.
8. **Report**: convention, mechanism, baseline size (or why doc-only), how to migrate baseline.

## Guardrails
- Never weaken gates/thresholds to pass.
- Do not duplicate policy across files; link source of truth (`AGENTS.md` / nearest AGENTS / ADR).
- Prefer one rule per convention and clear message.
- For cross-module/boundary conventions prefer ArchUnit/Modulith tests.

## Output (minimal doc when not automatable)
```markdown
# <title>
<one-sentence convention>
**Why**: <reason>
**Not enforced**: <why no exact deterministic check>
## Examples
<good> / <bad>
```