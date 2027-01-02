---
name: workflow-fix-ci
description: Fix failing GitHub PR/CI checks in a tight loop. Use when a PR has red checks or the user asks to watch/fix CI until green; inspect failed logs, apply minimal root-cause fix, run verify, push, and re-watch.
---

# Fix CI (ShopStack)

## Goal
Get the PR to green without weakening gates. Fix root cause, not symptoms.

## Inputs
- PR number/URL/branch (or current branch PR).
- Failing check name(s) / run URL if already known.

## Workflow
1. **Identify failure**
   - `gh pr checks <pr>` (or `node scripts/pr-watch.mjs <pr>` to watch).
   - Get failed run logs: `gh run view <run-id> --log-failed`.
   - Classify: format/lint/typecheck/test/build/coverage/contract drift/Modulith/security/e2e/flake.
2. **Reproduce locally (narrow first)**
   - Run the smallest relevant command first (module test, lint, typecheck, etc.).
   - If unclear, run the failing gate command from CI.
3. **Fix minimally**
   - Fix the root cause. Do **not** disable/skip tests, lower coverage, or weaken rules.
   - For flaky tests: make deterministic (no sleeps; fix async/await/state isolation).
4. **Verify before push**
   - Re-run the narrow command (green).
   - Run `pnpm verify` and confirm **exit code 0** on the final working tree.
5. **Commit + push + re-watch**
   - Commit with `workflow-git-commit`.
   - Push branch and watch: `node scripts/pr-watch.mjs <pr>` (or `gh pr checks <pr> --watch`).
   - Repeat until all required checks are green.
6. **Report**
   - What failed, root cause, fix, commands run (exit 0), and current PR checks status.

## Guardrails
- Never merge with red required checks.
- Never claim green without a real command exit 0.
- No secrets in logs/comments.
- If failure is external/transient, show evidence and rerun only with justification; prefer deterministic fix.
- Use worktree/branch hygiene per AGENTS (no unrelated files).
