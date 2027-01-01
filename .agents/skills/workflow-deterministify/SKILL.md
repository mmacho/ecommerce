---
name: workflow-deterministify
description: Audit repo conventions and code patterns, then enforce automatable ones with deterministic checks (lint/tests/scripts) using red-green proof. Use when turning AGENTS/skill/docs conventions or repeated code patterns into guardrails.
---

# Deterministify (ShopStack)

Turn conventions into deterministic guardrails: if it can be checked exactly, make it fail fast.

## Modes
`/workflow-deterministify [docs|patterns] [path]`
- `docs`: enforce written conventions (AGENTS/skills/docs/ADRs).
- `patterns`/`conventions`: mine competing code patterns and enforce the chosen one.
- no mode: docs first, then patterns. `path` narrows scope.

## Principles
- **Written first**: written conventions are team decisions.
- **Exact or skip**: no heuristic/guessy rules.
- **Baseline only shrinks**: existing violations can be baselined only when supported; never add new ones.
- **Red then green**: prove failure on violation and pass on compliant state.
- **No gate weakening**.

## Workflow
1. **Survey tooling** (see `references/new-tool.md` and repo scripts/configs). Know the real gate: `pnpm verify`.
2. **Collect conventions**: `references/docs.md` and/or `references/patterns.md`.
3. **Choose mechanism** per convention (prefer existing): formatter/lint/built-in rule/config rule/ArchUnit or tests/script/custom rule.
4. **Ask once** only for real ambiguity (new dependency, conflicting written rules, mined pattern with unclear winner). Use `references/ask.md`.
5. **Implement per convention**: rule/check + clear message + baseline (smallest unit) + minimal fix only when safe.
6. **Prove** red->green under real config; wire into gate when appropriate.
7. **Report** using `references/report.md`.

## ShopStack mapping (prefer these)
- Java structure/boundaries: ArchUnit, `ShopModularityTests`/Spring Modulith, Checkstyle/PMD.
- Format/style: Spotless + Spring Java Format, Prettier/ESLint.
- Contracts/config drift: existing `scripts/check-*.mjs`, OpenAPI drift checks.
- Behavior: JUnit/Vitest/Playwright tests at the narrowest level.

## Guardrails
- Run by area/batch; avoid big-bang repo-wide churn.
- Do not touch unrelated files.
- One convention = one rule/check = one clear message.
- If a rule cannot be exact, skip and report (or doc-only via `workflow-create-rule`).