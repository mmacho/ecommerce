---
name: workflow-landing-plane
description: Clean session close for agent work. Use when finishing a task/PR to leave a clean handoff: verification evidence, PR/CI status, no stray worktrees/branches, and updated backlog/notes.
---

# Landing the Plane (ShopStack)

## Goal
End a work session with no loose ends and honest handoff.

## Checklist
1. **Working tree state**
   - `git status` clean in the active worktree (or explain intentional leftovers).
   - No unrelated files staged/committed.
2. **Verification (real)**
   - Run the required checks for the change; before push/PR update run `pnpm verify` and confirm exit code 0.
   - Report exact commands and results; do not claim green if not run.
3. **PR / CI**
   - PR opened/updated with evidence (`workflow-create-pull-request`).
   - CI watched until green (`node scripts/pr-watch.mjs <pr>` / `workflow-fix-ci`). If blocked/red, state why.
4. **Worktree / branch hygiene**
   - If using a task worktree: after merge, remove it (`git worktree remove <path>`) and delete local branch if safe.
   - Do not leave merged task branches/worktrees behind without reason.
5. **Handoff notes**
   - Summarize: what changed, PR links/status, verification evidence, risks/follow-ups.
   - If there is a backlog/inventory (e.g. deterministify), update it when status changed.

## Guardrails
- Never "land" with unknown verification for code changes.
- Never hide failing CI.
- No destructive git cleanup (no force-delete branches/worktrees with unmerged work) without explicit confirmation.
