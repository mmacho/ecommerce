---
name: infra-github-actions-ci
description: Create or review GitHub repo/CI configuration for this repo. Use when changing GitHub Actions workflows, quality gates, caches, artifacts, permissions, security scanning, Dependabot, branch protection, PR/issue hygiene, or GitHub agentic config.
---

# GitHub Repo + Actions (ShopStack) — 10/10 baseline

## Official references (source of truth)
- GitHub Actions: https://docs.github.com/actions
- Workflow syntax: https://docs.github.com/actions/reference/workflow-syntax-for-github-actions
- Actions security hardening: https://docs.github.com/actions/security-guides/security-hardening-for-github-actions
- Dependabot: https://docs.github.com/code-security/dependabot
- Code scanning / CodeQL: https://docs.github.com/code-security/code-scanning
- Secret scanning: https://docs.github.com/code-security/secret-scanning
- Rulesets/branch protection: https://docs.github.com/repositories/configuring-branches-and-merges-in-your-repository
- Copilot custom instructions/agent skills: https://docs.github.com/es/copilot/concepts/customizations/agent-skills

## Agentic config (GitHub/Copilot/agents)
- Repo-wide agent instructions: `AGENTS.md` (and `apps/*/AGENTS.md`). Keep them as the source of truth.
- Copilot supports repository instructions (`.github/copilot-instructions.md`) and agent skills (`.github/skills` or supported agent paths). This repo uses `.agents/skills/` as canonical skills; keep frontmatter valid (`scripts/validate-skills.mjs`).
- Avoid conflicting instructions across AGENTS/Copilot/skill files; prefer one canonical rule + references.
- **MCP:** no GitHub MCP server is configured in this repo's Codex/OpenCode config. Not required; use `git`/`gh` CLI and GitHub web/API. If a GitHub MCP is added later, scope it minimally and never expose tokens in logs.

## Existing GitHub config (source of truth)
- Workflows: `.github/workflows/` (`ci-backend.yml`, `ci-frontend.yml`, `ci-e2e.yml`, `codeql.yml`, `gitleaks.yml`, `sbom-sca.yml`, `ci-keep-render-awake.yml`).
- Dependency updates: `.github/dependabot.yml` (maven, npm, github-actions).
- No CODEOWNERS/PR template/SECURITY.md yet — add when ownership/process is defined.

## Repo CI rules
- CI must run the same gates as local (`pnpm verify` / backend verify). Never weaken gates to make CI green.
- Least privilege: top-level `permissions: contents: read`; elevate only per-job (`security-events: write`, `id-token: write` for OIDC) and only where needed.
- Use `concurrency` with `cancel-in-progress: true` for PR/push workflows.
- Explicit `timeout-minutes` on every job.
- Pin actions at least to major versions; prefer SHA pinning for higher supply-chain security + Dependabot updates.
- Cache deterministically (`setup-java` Maven cache, `setup-node` pnpm cache). Never cache secrets.
- Upload useful artifacts on failure (surefire/failsafe, JaCoCo, Playwright traces, SBOM/scan reports).
- Use `pull_request` (not `pull_request_target`) unless you fully understand the privilege boundary; never run untrusted PR code with secrets/write tokens.

## Workflow patterns
- **Path filters:** include relevant code paths and the workflow file itself.
- **Services:** healthchecks + wait conditions (Postgres/Mailpit). Pin images.
- **Java/CodeQL:** set up Java 25; use CodeQL init/autobuild/analyze; keep `security-events: write`.
- **Secrets:** GitHub Secrets/vars only; OIDC for cloud auth (no long-lived cloud keys). No secrets in logs.
- **E2E:** real stack (Postgres + Mailpit + backend), deterministic seed/profile, upload traces on failure.

## GitHub ecosystem best practices
- **Branch protection/rulesets:** require CI checks, no force-push to main, review before merge (configure in GitHub settings).
- **Required status check names (gotcha):** rulesets match the **check-run context name** reported by GitHub Actions (usually the job `name`, e.g. `Spotless - Checkstyle - Modulith - JaCoCo - SpotBugs/PMD`), not the workflow name or the PR UI's prefixed label (`CI - Backend / ... (pull_request)`). When adding required checks, pick from the repo's actual check-run names (`gh pr checks <n>`, or GitHub API `commits/<sha>/check-runs`).
- **PR flow:** `gh pr create` / web → `gh pr checks <n>` / `gh run view --log-failed <run-id>` → merge only when green + review passes. Prefer **Squash and merge** (manual/confirmed): `gh pr merge <n> --squash --delete-branch`. Do not auto-merge by default.
- **Security & quality:** enable Dependabot alerts/updates, secret scanning/push protection, code scanning (CodeQL), dependency review as needed.
- **PRs/issues:** small PRs, template/checklist, link issue/spec; avoid committing generated secrets.
- **Releases/deploys:** environments with protection rules and scoped secrets; prefer OIDC.

## When changing workflows
- Keep local parity: `pnpm verify` and relevant focused runs before push.
- Prefer reusable workflows/composite actions only when duplication is real.
- For schedule workflows, set timeout and consider disabling noisy jobs on forks.

## Review checklist
[ ] minimal permissions  [ ] path filters  [ ] timeout  [ ] concurrency  [ ] cache  [ ] artifacts on failure  [ ] no secret leaks  [ ] gate parity with local  [ ] action versions/SHA policy  [ ] services healthy  [ ] docs/skills updated if process changes
