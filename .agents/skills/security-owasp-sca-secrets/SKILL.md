---
name: security-owasp-sca-secrets
description: Run OWASP dependency (SCA) and secrets exposure review for ShopStack. Use when adding/updating dependencies (Maven/pnpm), changing CI/Docker/config/env files, before release, or on periodic security audit. Do not use for feature logic review unrelated to deps/secrets.
---

# OWASP SCA + Secrets Review (ShopStack)

## Reference (pinned)
- Playbook: `OWASP/secure-agent-playbook` commit `65d4efd2cd0b081d52101e9708792b944e4ddebb` (2026-10-15).
- Plays: `plugins/code-security-skills/plays/sca-audit.md`, `plugins/code-security-skills/plays/secrets-scan.md`.
- Output format: `docs/security/reviews/TEMPLATE-owasp-agentic-review.md`.

## When / triggers
- Dependency bumps (`pom.xml`, `package.json`, `pnpm-lock.yaml`), new SDK/library.
- Changes to `.env*`, Docker/Compose, GitHub Actions, deployment config.
- Pre-release / periodic audit.

## Context to load (minimum)
- Diff + dependency manifests/lockfiles + CI/infra files in scope.
- `AGENTS.md` rules: no secrets in repo, env vars for config.
- Existing gates: `pnpm verify`, SpotBugs/FindSecBugs/PMD (not CVE-complete).

## Procedure (reproducible)
1. Declare scope, SHAs, play(s), tooling available.
2. **SCA** (follow play): inventory direct/transitive deps; identify known CVEs; assess reachability/exploitability in ShopStack; prioritize by severity + exposure.
3. **Secrets scan** (follow play): scan tracked files/history scope as requested for keys/tokens/passwords/private keys; validate true/false positive; confirm no live secrets committed.
4. Record evidence: package/version/CVE or file/line/redacted snippet + source (commit/config). Never paste real secret values in report.
5. Write report to `docs/security/reviews/YYYY-MM-DD-sca-secrets-<scope>.md`.
6. Propose remediation: bump/patch/remove dep, rotate/revoke exposed secret, add deterministic gate.

## ShopStack-specific checks
- Backend: Maven deps, Spring Boot/BOM-managed versions, plugin CVEs.
- Frontend: pnpm deps/lockfile, build/test tooling.
- Infra/CI: GitHub Actions secrets usage, Docker/Compose envs, `.env.example` placeholders only.
- Treat any real credential as confirmed critical until rotated/revoked.

## Guardrails
- Redact secrets in evidence (`abcd...wxyz`/type only). Do not print full secrets.
- Prefer deterministic tools when available; document tool/version/command used.
- `pnpm verify` remains authoritative for regressions.