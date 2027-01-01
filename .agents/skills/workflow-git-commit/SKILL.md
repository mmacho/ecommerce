---
name: workflow-git-commit
description: Create a git commit following Conventional Commits for this repo. Use when the user asks to commit changes, craft a commit message, or record agent co-authorship.
---

# Git Commit (ShopStack)

## Goal
Create a single, clean commit for the intended changes. Never push unless the user asks.

## Workflow
1. Inspect context (if message not provided): `git status --short`, `git diff --staged` and/or `git diff`, recent `git log -n 5 --oneline`.
2. Confirm scope: include only files related to the task. If unrelated changes are present, ask before staging/committing them.
3. Stage intentionally (`git add <paths>`). Avoid `git add -A` when unrelated files exist.
4. Write the commit message using `references/commit-messages.md`.
5. Add agent co-author trailer when an agent/tool participated.
6. Run `git commit` (no `--no-verify` unless user explicitly asks). Do not push.

## Co-author (required when agent participated)
Add one trailer:
```text
Co-Authored-By: {tool} - {model.name} {model.version} ({model.reasoning_effort}) <{tooling_email}>
```
- tool: `OpenCode` / `Codex` / `Claude Code` / `Cursor` / `Copilot` (use the real one)
- model: real model name/version/reasoning effort used
- tooling_email: `opencode@opencode.ai` (OpenCode), `codex@openai.com` (Codex), `noreply@anthropic.com` (Claude Code), `cursoragent@cursor.com` (Cursor), `copilot@github.com` (Copilot)

## Guardrails
- Never commit secrets (`.env`, tokens, credentials).
- Never weaken gates or skip hooks to "make it pass".
- If the user gives the exact message, use it (but keep/add co-author trailer when applicable).
- Prefer one logical commit; split only if user asks.