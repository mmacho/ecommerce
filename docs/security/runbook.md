# Security / Supply Chain Runbook

## Repository settings (GitHub)

- Enable **Secret scanning** and **Push protection** in repository settings.
- Enable **Dependabot alerts** and security updates (recommended).
- Keep CodeQL and Gitleaks workflows required for protected branches.

## CI gates

- `codeql.yml`: static analysis for Java.
- `gitleaks.yml`: secret scanning in git history/changes.
- `sbom-sca.yml`: generates CycloneDX SBOM (`apps/backend/target/bom.json`) and scans with Trivy.

## Vulnerability policy

- CI fails on **HIGH/CRITICAL** vulnerabilities (ignore unfixed as configured in workflow).
- Temporary allowlist only with: owner, justification, expiry date, and tracking issue.
- Remove allowlist entries when fixed/upgraded.

## Local checks

```bash
cd apps/backend
./mvnw -B -ntp verify
./mvnw -B -ntp -Plocal-sbom verify
./mvnw -B -ntp -Plocal-owasp dependency-check:check
```

`local-owasp` uses `apps/backend/owasp-suppressions.xml` only for narrow, justified suppressions (confirmed false positives or no upstream fix yet). Each suppression must include rationale and be reviewed/removed on dependency upgrades.

## OWASP agentic security reviews (reproducible)

Use the OWASP Secure Agent Playbook (pinned by commit SHA in the skill/report) as the procedure source. Agentic reviews complement deterministic gates; they do **not** replace `pnpm verify`.

### Triggers (when to run)
- Auth/authZ/session/JWT/M2M/OIDC changes.
- New or changed API endpoints, ownership/BOLA-sensitive resources, webhooks, payments.
- Dependency bumps, CI/Docker/env/config/secret handling changes.
- MCP/agent tooling/config changes (`/mcp`, MCP servers, agent permissions).
- Pre-release review or periodic security audit.

### How to run (minimum)
1. Pick the scope (diff/files/module) and the matching skill wrapper in `.agents/skills/security-owasp-*`.
2. Record repo SHA + playbook SHA + play(s) used.
3. Follow the play procedure and collect evidence (`file:line`, behavior, command output). No evidence = not confirmed.
4. Write report to `docs/security/reviews/YYYY-MM-DD-<scope>.md` using `docs/security/reviews/TEMPLATE-owasp-agentic-review.md`.
5. Open follow-up issue/OpenSpec change for confirmed High/Critical findings; link evidence.

### Skills / plays mapping
- `security-owasp-api-review` → OWASP API Top 10 review for `/api/**` (BOLA/BFLA/auth/rate limit/misconfig).
- `security-owasp-code-review` → OWASP Top 10 code/web review (backend + Angular).
- `security-owasp-sca-secrets` → SCA CVE + secrets scan (Maven/pnpm/CI/config).
- `security-owasp-mcp-agent` → MCP server review + agent security audit (only when MCP/agent surface applies).

## DAST local (OWASP ZAP)

- On-demand local DAST (no CI/prod gate): `docs/security/dast-zap.md`.
- Modes: baseline (passive), API scan (OpenAPI, with/without JWT auth), full scan (active, local only).
- Full scan uses disposable Postgres (`infra/docker-compose.zap.yml`, port 5433) to avoid polluting dev DB.
- Reports: `.zap-reports/` (gitignored). Run only against local/test environments.