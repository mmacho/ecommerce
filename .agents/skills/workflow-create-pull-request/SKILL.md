---
name: workflow-create-pull-request
description: Create or update a GitHub pull request with clear summary, evidence, honest verification, and rollback notes. Use when opening/updating a PR or preparing PR text after pushing a branch.
---

# Create Pull Request (ShopStack)

## Goal
Produce a PR description that lets reviewers validate behavior and risk quickly. Align with `.github/pull_request_template.md` and `REVIEW.md`.

## Workflow
1. Gather facts: `git status`, branch, commits (`git log --oneline main..HEAD`), full diff (`git diff main...HEAD`), linked OpenSpec/issue.
2. Run/collect verification evidence. Never claim checks passed unless run (exit 0). Include `pnpm verify` result when required.
3. Build body using `references/pull-request-template.md` (or repo template). Fill with real facts; delete N/A sections only when safe.
4. Create/update PR with `gh pr create` / `gh pr edit --body-file ...`.
5. After push, run PR CI loop: `node scripts/pr-watch.mjs <pr>` (or `gh pr checks <pr> --watch`). Fix root cause if red.

## Required content
- **Summary/Why**: problem and outcome.
- **Spec/Issue**: OpenSpec change and/or issue link.
- **What changed**: key decisions (not commit dump).
- **Verification**: exact commands run + result; what was NOT checked.
- **Risk/Rollback**: risk level and concrete rollback.
- **Deploy steps**: only when manual action needed (before/after deploy), with exact commands.

## Evidence (Codely-style, when applicable)
- UI/visual: before/after screenshots (same viewport/state). Use matrix for desktop/mobile when relevant.
- Flow: short GIF/video or step-by-step evidence.
- Architecture/boundaries: small before/after diagram (Mermaid) when structure changed.
- API/behavior without UI: request/response or command/output snippets.
- If no observable visual/architecture change: mark Evidence as `N/A` and explain why.

## Guardrails
- No secrets/tokens in PR text, logs, or screenshots.
- Do not weaken gates or mark checkboxes dishonestly.
- Do not auto-assign/auto-label unless user asked.
- Prefer small PRs tied to one OpenSpec change/slice.